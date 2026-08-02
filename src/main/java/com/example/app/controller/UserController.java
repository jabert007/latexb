package com.example.app.controller;

import com.example.app.domain.User;
import com.example.app.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfile(@AuthenticationPrincipal User user) {
        Map<String, Object> profile = Map.of(
                "id", user.getId(),
                "mobileNumber", user.getMobileNumber(),
                "name", user.getName(),
                "address", user.getAddress() != null ? user.getAddress() : "",
                "state", user.getState() != null ? user.getState() : "",
                "district", user.getDistrict() != null ? user.getDistrict() : "",
                "pincode", user.getPincode() != null ? user.getPincode() : ""
        );

        return ResponseEntity.ok(ApiResponse.success("Profile retrieved successfully", profile));
    }
}
