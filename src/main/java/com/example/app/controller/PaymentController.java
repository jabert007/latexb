package com.example.app.controller;

import com.example.app.domain.User;
import com.example.app.dto.ApiResponse;
import com.example.app.dto.PaymentRequest;
import com.example.app.dto.PaymentVerifyRequest;
import com.example.app.dto.ManualPaymentRequest;
import com.example.app.dto.PaymentApprovalRequest;
import com.example.app.dto.PaymentAdminVerificationRequest;
import com.example.app.dto.SmsStatusUpdateRequest;
import com.example.app.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/plan")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPlan(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false, defaultValue = "subscription") String detail) {
        Map<String, Object> plan = paymentService.getPlanForUser(user, detail);
        return ResponseEntity.ok(ApiResponse.success("Subscription status retrieved", plan));
    }

    @PostMapping("/create-order")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createOrder(
            @AuthenticationPrincipal User user,
            @RequestBody(required = false) PaymentRequest request
    ) {
        Map<String, Object> order = paymentService.createOrder(user, request);
        return ResponseEntity.ok(ApiResponse.success("Payment order created successfully", order));
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verifyAndActivate(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PaymentVerifyRequest request
    ) {
        ApiResponse<Map<String, Object>> response = paymentService.verifyAndActivateSubscription(user, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/submit")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitPayment(
            @AuthenticationPrincipal User user, @Valid @RequestBody ManualPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payment submitted for approval", paymentService.submitPayment(user, request)));
    }

    @PostMapping("/approve")
    public ResponseEntity<ApiResponse<Map<String, Object>>> approvePayment(
            @AuthenticationPrincipal User user, @Valid @RequestBody PaymentApprovalRequest request) {
        return ResponseEntity.ok(paymentService.approvePayment(user, request.getPaymentReference()));
    }

    @PostMapping("/admin/verify")
    public ResponseEntity<ApiResponse<Map<String, Object>>> adminVerifyPayment(
            @Valid @RequestBody PaymentAdminVerificationRequest request) {
        return ResponseEntity.ok(paymentService.verifyPayment(request));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPaymentStatus(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success("Payment status retrieved", paymentService.getPaymentStatus(user)));
    }

    @PatchMapping("/sms-status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateSmsStatus(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody SmsStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("SMS status updated",
                paymentService.updateSmsStatus(user, request)));
    }
}
