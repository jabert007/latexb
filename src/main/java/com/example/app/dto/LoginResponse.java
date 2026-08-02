package com.example.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {

    private boolean success;
    private String message;
    private String sessionId;
    private Long userId;
    private String mobileNumber;
    private String name;
    private boolean subscribed;
    private boolean rubberPriceEnabled;
    private boolean smsAlertEnabled;
}
