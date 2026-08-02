package com.example.app.integration;

import com.example.app.domain.User;
import com.example.app.dto.LoginRequest;
import com.example.app.dto.PaymentVerifyRequest;
import com.example.app.dto.RegisterRequest;
import com.example.app.repository.PaymentRepository;
import com.example.app.repository.RubberPriceRepository;
import com.example.app.repository.SubscriptionRepository;
import com.example.app.repository.UserRepository;
import com.example.app.repository.UserSessionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthRegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSessionRepository userSessionRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RubberPriceRepository rubberPriceRepository;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        subscriptionRepository.deleteAll();
        rubberPriceRepository.deleteAll();
        userSessionRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Should return INVALID_SESSION standardized error format when session is missing or invalid")
    void invalidSession_ShouldReturnStandardizedError() throws Exception {
        mockMvc.perform(get("/api/v1/user/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_SESSION"))
                .andExpect(jsonPath("$.message").value("Session expired. Please login again."));
    }

    @Test
    @DisplayName("Full Payment & Subscription flow: ₹5 first month payment unlocks rubber price access")
    void paymentAndSubscriptionFlow_Success() throws Exception {
        // 1. Register & Login User
        RegisterRequest regRequest = RegisterRequest.builder()
                .mobileNumber("9876543210")
                .name("Jabert")
                .build();
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regRequest)))
                .andExpect(status().isOk());

        LoginRequest loginRequest = LoginRequest.builder()
                .mobileNumber("9876543210")
                .build();
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String sessionId = objectMapper.readTree(loginResult.getResponse().getContentAsString()).get("sessionId").asText();

        // 2. Check Plan Pricing -> Should be ₹5 for 1st Month
        mockMvc.perform(get("/api/v1/payment/plan")
                        .header("X-Session-ID", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(5.0))
                .andExpect(jsonPath("$.data.isFirstMonth").value(true));

        // 3. Attempt to access price BEFORE payment -> SUBSCRIPTION_REQUIRED error
        mockMvc.perform(get("/api/v1/price/today")
                        .header("X-Session-ID", sessionId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SUBSCRIPTION_REQUIRED"));

        // 4. Create Payment Order
        MvcResult orderResult = mockMvc.perform(post("/api/v1/payment/create-order")
                        .header("X-Session-ID", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(5.0))
                .andReturn();

        String orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("data").get("orderId").asText();

        // 5. Verify & Activate ₹5 Subscription
        PaymentVerifyRequest verifyRequest = PaymentVerifyRequest.builder()
                .gatewayPaymentId(orderId)
                .remarks("Paid via GPay UPI Test")
                .build();

        mockMvc.perform(post("/api/v1/payment/verify")
                        .header("X-Session-ID", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.amountPaid").value(5.0));

        // 6. Request price AFTER payment -> UNLOCKED (200 OK)
        mockMvc.perform(get("/api/v1/price/today")
                        .header("X-Session-ID", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        User user = userRepository.findByMobileNumber("9876543210").orElseThrow();
        assertTrue(subscriptionRepository.hasActiveSubscription(user, java.time.LocalDate.now()));
    }
}
