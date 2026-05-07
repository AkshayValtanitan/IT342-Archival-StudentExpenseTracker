package edu.cit.archival.studentexpensetracker.expense;

import edu.cit.archival.studentexpensetracker.auth.User;
import edu.cit.archival.studentexpensetracker.auth.UserRepository;
import edu.cit.archival.studentexpensetracker.category.CategoryRepository;
import edu.cit.archival.studentexpensetracker.group.Group;
import edu.cit.archival.studentexpensetracker.group.GroupMemberRepository;
import edu.cit.archival.studentexpensetracker.group.GroupRepository;
import edu.cit.archival.studentexpensetracker.shared.ApiResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final CategoryRepository categoryRepository;

    public ExpenseController(ExpenseRepository expenseRepository,
            UserRepository userRepository,
            GroupRepository groupRepository,
            GroupMemberRepository groupMemberRepository,
            CategoryRepository categoryRepository) {
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.categoryRepository = categoryRepository;
    }

    @PostMapping
    public ResponseEntity<ApiResponse> addExpense(@RequestBody ExpenseRequest request,
            HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        if (request.getDescription() == null || request.getDescription().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Description is required"));
        }
        if (request.getAmount() == null || request.getAmount().doubleValue() <= 0) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Amount must be greater than 0"));
        }
        if (request.getDate() == null) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Date is required"));
        }

        Expense expense = new Expense();
        expense.setUser(user);
        expense.setDescription(request.getDescription().trim());
        expense.setAmount(request.getAmount());
        expense.setDate(request.getDate());

        // Set category
        if (request.getCategoryId() != null) {
            categoryRepository.findById(request.getCategoryId())
                    .ifPresent(expense::setCategory);
        }

        // Handle GROUP expense
        if ("GROUP".equalsIgnoreCase(request.getType())) {
            if (request.getGroupId() == null) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse(false, "Group ID is required for group expenses"));
            }
            Group group = groupRepository.findById(request.getGroupId()).orElse(null);
            if (group == null)
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse(false, "Group not found"));

            if (!groupMemberRepository.existsByGroupAndUser(group, user)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiResponse(false, "You are not a member of this group"));
            }
            expense.setGroup(group);
            expense.setType(Expense.Type.GROUP);
        } else {
            expense.setType(Expense.Type.PERSONAL);
        }

        expenseRepository.save(expense);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse(true, "Expense added"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getExpenses(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        List<Expense> expenses = expenseRepository.findAllVisibleToUser(user);
        List<Map<String, Object>> data = expenses.stream()
                .map(e -> buildExpenseMap(e))
                .collect(Collectors.toList());

        return ResponseEntity.ok(new ApiResponse(true, "Success", data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getExpense(@PathVariable Long id, HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        Expense expense = expenseRepository.findById(id).orElse(null);
        if (expense == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(false, "Expense not found"));

        if (!canAccess(user, expense)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "Access denied"));
        }

        return ResponseEntity.ok(new ApiResponse(true, "Success", buildExpenseMap(expense)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateExpense(@PathVariable Long id,
            @RequestBody ExpenseRequest request,
            HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        Expense expense = expenseRepository.findById(id).orElse(null);
        if (expense == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(false, "Expense not found"));

        if (!expense.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "You can only edit your own expenses"));
        }

        if (request.getDescription() != null)
            expense.setDescription(request.getDescription().trim());
        if (request.getAmount() != null)
            expense.setAmount(request.getAmount());
        if (request.getDate() != null)
            expense.setDate(request.getDate());
        if (request.getCategoryId() != null) {
            categoryRepository.findById(request.getCategoryId())
                    .ifPresent(expense::setCategory);
        }

        expenseRepository.save(expense);
        return ResponseEntity.ok(new ApiResponse(true, "Expense updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteExpense(@PathVariable Long id, HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        Expense expense = expenseRepository.findById(id).orElse(null);
        if (expense == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(false, "Expense not found"));

        if (!expense.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "You can only delete your own expenses"));
        }

        expenseRepository.delete(expense);
        return ResponseEntity.ok(new ApiResponse(true, "Expense deleted"));
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private Map<String, Object> buildExpenseMap(Expense e) {
        return Map.of(
                "id", e.getId(),
                "description", e.getDescription(),
                "amount", e.getAmount(),
                "date", e.getDate().toString(),
                "type", e.getType().name(),
                "category", e.getCategory() != null ? e.getCategory().getName() : "Uncategorized",
                "categoryId", e.getCategory() != null ? e.getCategory().getId() : 0,
                "groupId", e.getGroup() != null ? e.getGroup().getId() : 0,
                "groupName", e.getGroup() != null ? e.getGroup().getName() : "",
                "addedBy", e.getUser().getName());
    }

    private boolean canAccess(User user, Expense expense) {
        if (expense.getUser().getId().equals(user.getId()))
            return true;
        if (expense.getType() == Expense.Type.GROUP && expense.getGroup() != null) {
            return groupMemberRepository.existsByGroupAndUser(expense.getGroup(), user);
        }
        return false;
    }

    private User getSessionUser(HttpSession session) {
        String email = (String) session.getAttribute("email");
        if (email == null)
            return null;
        return userRepository.findByEmail(email).orElse(null);
    }

    private ResponseEntity<ApiResponse> unauthorized() {
        return ResponseEntity.status(401).body(new ApiResponse(false, "Not logged in"));
    }
}