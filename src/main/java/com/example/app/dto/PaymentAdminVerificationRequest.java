package com.example.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PaymentAdminVerificationRequest {
    @NotBlank(message = "Payment reference is required")
    private String paymentReference;

    @NotBlank(message = "Payment status is required")
    @Pattern(regexp = "[SPF]", message = "Payment status must be S, P or F")
    private String status;

    private String remarks;
}
