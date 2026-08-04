package com.example.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PaymentApprovalRequest {
    @NotBlank(message = "Payment reference is required")
    private String paymentReference;
}
