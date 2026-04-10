package edu.cit.archival.studentexpensetracker.controller;

import edu.cit.archival.studentexpensetracker.dto.ApiResponse;
import edu.cit.archival.studentexpensetracker.dto.CategoryRequest;
import edu.cit.archival.studentexpensetracker.entity.Category;
import edu.cit.archival.studentexpensetracker.entity.User;
import edu.cit.archival.studentexpensetracker.repository.CategoryRepository;
import edu.cit.archival.studentexpensetracker.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public CategoryController(CategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getCategories(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        List<Category> categories = categoryRepository.findByUserIsNullOrUser(user);
        List<Map<String, Object>> data = categories.stream()
                .map(c -> Map.<String, Object>of(
                        "id", c.getId(),
                        "name", c.getName(),
                        "custom", c.isCustom()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(new ApiResponse(true, "Success", data));
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createCategory(@RequestBody CategoryRequest request,
            HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        if (request.getName() == null || request.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Category name is required"));
        }

        Category category = new Category(request.getName().trim(), true, user);
        categoryRepository.save(category);
        return ResponseEntity.ok(new ApiResponse(true, "Category created"));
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