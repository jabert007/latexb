package com.example.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManualPaymentRequest {

    @NotBlank(message = "Transaction reference or UTR is required")
    private String transactionRef;

    private String remarks;
}
