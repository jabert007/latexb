package com.example.app.controller;

import com.example.app.domain.User;
import com.example.app.dto.ApiResponse;
import com.example.app.dto.RubberPriceDTO;
import com.example.app.dto.PriceForecastDTO;
import com.example.app.service.RubberPriceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/price")
@RequiredArgsConstructor
public class RubberPriceController {

    private final RubberPriceService rubberPriceService;

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<List<RubberPriceDTO>>> getTodayPrice(@AuthenticationPrincipal User user) {
        List<RubberPriceDTO> prices = rubberPriceService.getTodayPrices(user);
        return ResponseEntity.ok(ApiResponse.success("Rubber prices retrieved successfully", prices));
    }

    @GetMapping("/recent-and-prediction")
    public ResponseEntity<ApiResponse<PriceForecastDTO>> getRecentAndPrediction(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.success("Recent rubber prices and prediction retrieved",
                rubberPriceService.getRecentPricesAndPrediction(user)));
    }

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<List<RubberPriceDTO>>> getMonthlyPrices(
            @AuthenticationPrincipal User user,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(ApiResponse.success("Monthly rubber prices retrieved successfully",
                rubberPriceService.getMonthlyPrices(user, year, month)));
    }
}
