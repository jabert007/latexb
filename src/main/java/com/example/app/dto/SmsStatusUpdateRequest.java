package com.example.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SmsStatusUpdateRequest {
    @NotBlank(message = "SMS status is required")
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "SMS status must be ACTIVE or INACTIVE")
    private String smsStatus;
}
