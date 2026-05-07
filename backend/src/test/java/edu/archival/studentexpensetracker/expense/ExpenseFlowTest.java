package edu.archival.studentexpensetracker.expense;

import edu.cit.archival.studentexpensetracker.shared.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.springframework.http.ResponseEntity;

import edu.cit.archival.studentexpensetracker.StudentExpenseTrackerApplication;

import org.springframework.http.HttpStatus;

@SpringBootTest(
    classes = StudentExpenseTrackerApplication.class, 
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
public class ExpenseFlowTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    public void fullUserJourneyTest() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // --- 1. REGISTRATION ---
        // Using "name" instead of "username" to match your AuthController
        Map<String, String> regData = Map.of(
            "name", "Test User",
            "email", "test" + System.currentTimeMillis() + "@example.com",
            "password", "password123"
        );

        HttpEntity<Map<String, String>> regEntity = new HttpEntity<>(regData, headers);
        
        ResponseEntity<ApiResponse> regResponse = restTemplate.postForEntity(
            "/api/auth/register", 
            regEntity, 
            ApiResponse.class
        );

        // Your controller returns 201 (CREATED)
        assertEquals(HttpStatus.CREATED, regResponse.getStatusCode());
        assertTrue(regResponse.getBody().isSuccess());

        // --- 2. LOGIN ---
        Map<String, String> loginData = Map.of(
            "email", regData.get("email"),
            "password", regData.get("password")
        );

        HttpEntity<Map<String, String>> loginEntity = new HttpEntity<>(loginData, headers);

        // TestRestTemplate automatically handles cookies/sessions for you
        ResponseEntity<ApiResponse> loginResponse = restTemplate.postForEntity(
            "/api/auth/login", 
            loginEntity, 
            ApiResponse.class
        );

        assertEquals(HttpStatus.OK, loginResponse.getStatusCode());
        assertTrue(loginResponse.getBody().isSuccess());

        // --- 3. LOGOUT (Optional Verification) ---
        ResponseEntity<ApiResponse> logoutResponse = restTemplate.postForEntity(
            "/api/auth/logout", 
            null, 
            ApiResponse.class
        );

        assertEquals(HttpStatus.OK, logoutResponse.getStatusCode());
        assertTrue(logoutResponse.getBody().isSuccess());
    }
}