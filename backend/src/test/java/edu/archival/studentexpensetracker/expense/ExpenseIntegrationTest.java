package edu.archival.studentexpensetracker.expense;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.cit.archival.studentexpensetracker.auth.User;
import edu.cit.archival.studentexpensetracker.auth.UserRepository;
import edu.cit.archival.studentexpensetracker.category.Category;
import edu.cit.archival.studentexpensetracker.category.CategoryRepository;
import edu.cit.archival.studentexpensetracker.group.*;
import edu.cit.archival.studentexpensetracker.expense.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;


import edu.cit.archival.studentexpensetracker.StudentExpenseTrackerApplication;


@SpringBootTest(
    classes = StudentExpenseTrackerApplication.class, 
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@AutoConfigureMockMvc
@Transactional // Rolls back database changes after each test
public class ExpenseIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private GroupRepository groupRepository;
    @Autowired private GroupMemberRepository groupMemberRepository;
    @Autowired private ExpenseRepository expenseRepository;

    private User owner;
    private User otherUser;
    private Category generalCategory;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        // 1. Create Users
        owner = userRepository.save(new User("Owner", "owner@test.com", "password"));
        otherUser = userRepository.save(new User("Other", "other@test.com", "password"));

        // 2. Create a Category
        generalCategory = categoryRepository.save(new Category("Food", false, null));

        // 3. Setup Session for the Owner
        session = new MockHttpSession();
        session.setAttribute("email", owner.getEmail());
    }

    @Test
    void shouldAddAndRetrievePersonalExpense() throws Exception {
        ExpenseRequest request = new ExpenseRequest();
        request.setDescription("Lunch at CIT");
        request.setAmount(new BigDecimal("150.00"));
        request.setDate(LocalDate.now());
        request.setCategoryId(generalCategory.getId());
        request.setType("PERSONAL");

        // Test Add
        mockMvc.perform(post("/api/expenses")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Expense added")));

        // Test Retrieve
        mockMvc.perform(get("/api/expenses").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].description", is("Lunch at CIT")))
                .andExpect(jsonPath("$.data[0].amount", is(150.0)));
    }

    @Test
    void shouldNotAllowDeletingOthersExpense() throws Exception {
        // Create an expense owned by 'otherUser'
        Expense othersExpense = new Expense();
        othersExpense.setUser(otherUser);
        othersExpense.setDescription("Hidden Expense");
        othersExpense.setAmount(new BigDecimal("500"));
        othersExpense.setDate(LocalDate.now());
        othersExpense = expenseRepository.save(othersExpense);

        // Try to delete it using 'owner' session
        mockMvc.perform(delete("/api/expenses/" + othersExpense.getId()).session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("only delete your own")));
    }

    @Test
    void shouldHandleGroupExpenseVisibility() throws Exception {
        // 1. Create a Group and add Owner as a member
        Group studyGroup = new Group();
        studyGroup.setName("Study Group");
        studyGroup.setCreatedBy(owner);
        studyGroup = groupRepository.save(studyGroup);
        groupMemberRepository.save(new GroupMember(studyGroup, owner));

        // 2. Add Group Expense via API
        ExpenseRequest groupReq = new ExpenseRequest();
        groupReq.setDescription("Project Materials");
        groupReq.setAmount(new BigDecimal("1000"));
        groupReq.setDate(LocalDate.now());
        groupReq.setType("GROUP");
        groupReq.setGroupId(studyGroup.getId());

        mockMvc.perform(post("/api/expenses").session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(groupReq)))
                .andExpect(status().isCreated());

        // 3. Verify Other User (not in group) cannot see it
        MockHttpSession otherSession = new MockHttpSession();
        otherSession.setAttribute("email", otherUser.getEmail());

        mockMvc.perform(get("/api/expenses").session(otherSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0))); // Empty list
    }

    @Test
    void shouldReturnBadRequestForInvalidData() throws Exception {
        ExpenseRequest invalidRequest = new ExpenseRequest();
        invalidRequest.setDescription(""); // Empty
        invalidRequest.setAmount(new BigDecimal("-10")); // Negative

        mockMvc.perform(post("/api/expenses").session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }
}