package com.example.app.service;

import com.example.app.domain.User;
import com.example.app.domain.UserSession;
import com.example.app.dto.ApiResponse;
import com.example.app.dto.LoginRequest;
import com.example.app.dto.LoginResponse;
import com.example.app.dto.RegisterRequest;
import com.example.app.repository.UserRepository;
import com.example.app.repository.SubscriptionRepository;
import com.example.app.exception.ApiException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final SubscriptionRepository subscriptionRepository;

    @Transactional
    public ApiResponse<Void> register(RegisterRequest request) {
        if (userRepository.existsByMobileNumber(request.getMobileNumber())) {
            throw new ApiException("MOBILE_NUMBER_EXISTS", "Mobile number already exists", HttpStatus.BAD_REQUEST);
        }

        User user = User.builder()
                .mobileNumber(request.getMobileNumber())
                .name(request.getName())
                .address(request.getAddress())
                .state(request.getState())
                .district(request.getDistrict())
                .pincode(request.getPincode())
                .active(true)
                .build();

        userRepository.save(user);

        return new ApiResponse<>(true, "Registration Successful");
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByMobileNumber(request.getMobileNumber())
                .orElseThrow(() -> new IllegalArgumentException("User not registered with mobile number: " + request.getMobileNumber()));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("User account is inactive");
        }

        UserSession session = sessionService.createSession(user, request.getDeviceName(), request.getAppVersion());
        boolean subscribed = subscriptionRepository.hasActiveSubscription(user, LocalDate.now());

        return LoginResponse.builder()
                .success(true)
                .message("Login Successful")
                .sessionId(session.getSessionId())
                .userId(user.getId())
                .mobileNumber(user.getMobileNumber())
                .name(user.getName())
                .subscribed(subscribed)
                .rubberPriceEnabled(subscribed)
                .smsAlertEnabled(subscribed)
                .build();
    }

    @Transactional
    public ApiResponse<Void> logout(String sessionId) {
        sessionService.invalidateSession(sessionId);
        return new ApiResponse<>(true, "Logout Successful");
    }
}
