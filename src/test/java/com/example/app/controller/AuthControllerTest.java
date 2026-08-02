package com.example.app.controller;

import com.example.app.dto.ApiResponse;
import com.example.app.dto.LoginRequest;
import com.example.app.dto.LoginResponse;
import com.example.app.dto.RegisterRequest;
import com.example.app.security.CustomAuthenticationEntryPoint;
import com.example.app.service.AuthService;
import com.example.app.service.SessionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private SessionService sessionService;

    @MockitoBean
    private CustomAuthenticationEntryPoint customAuthenticationEntryPoint;

    @Test
    @DisplayName("Should return 200 OK with success message when registration payload is valid")
    void register_ShouldReturnSuccessResponse() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .mobileNumber("9876543210")
                .name("Jabert")
                .address("Marthandam")
                .state("Tamil Nadu")
                .district("Kanyakumari")
                .pincode("629165")
                .build();

        ApiResponse<Void> response = new ApiResponse<>(true, "Registration Successful");
        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Registration Successful"));
    }

    @Test
    @DisplayName("Should return 200 OK with session ID on login")
    void login_ShouldReturnSessionId() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .mobileNumber("9876543210")
                .deviceName("Android")
                .appVersion("1.0.0")
                .build();

        LoginResponse response = LoginResponse.builder()
                .success(true)
                .message("Login Successful")
                .sessionId("test-session-uuid-12345")
                .userId(1L)
                .mobileNumber("9876543210")
                .name("Jabert")
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.sessionId").value("test-session-uuid-12345"));
    }
}
