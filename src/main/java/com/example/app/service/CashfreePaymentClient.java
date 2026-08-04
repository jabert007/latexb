package com.example.app.service;

import com.example.app.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CashfreePaymentClient {
    private final RestClient.Builder restClientBuilder;

    @Value("${cashfree.enabled:true}")
    private boolean enabled;
    @Value("${cashfree.base-url:https://sandbox.cashfree.com/pg}")
    private String baseUrl;
    @Value("${cashfree.api-version:2026-01-01}")
    private String apiVersion;
    @Value("${cashfree.client-id:}")
    private String clientId;
    @Value("${cashfree.client-secret:}")
    private String clientSecret;
    @Value("${cashfree.credentials-file:APIKey.csv}")
    private String credentialsFile;

    public Map<String, Object> createOrder(String orderId, BigDecimal amount, String name, String mobile) {
        if (!enabled) {
            return Map.of("order_id", orderId, "payment_session_id", "TEST_SESSION_" + orderId);
        }
        loadCredentialsFromFileIfNeeded();
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new ApiException("PAYMENT_CONFIGURATION_ERROR", "Cashfree credentials are not configured");
        }

        Map<String, Object> customer = Map.of(
                "customer_id", mobile,
                "customer_name", name,
                "customer_phone", mobile
        );
        Map<String, Object> body = new HashMap<>();
        body.put("order_id", orderId);
        body.put("order_amount", amount);
        body.put("order_currency", "INR");
        body.put("customer_details", customer);

        try {
            Map<String, Object> response = restClientBuilder.baseUrl(baseUrl).build()
                    .post()
                    .uri("/orders")
                    .header("x-client-id", clientId)
                    .header("x-client-secret", clientSecret)
                    .header("x-api-version", apiVersion)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, result) -> {
                        throw new ApiException("PAYMENT_GATEWAY_ERROR", "Cashfree order creation failed");
                    })
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {});
            if (response == null || response.get("payment_session_id") == null) {
                throw new ApiException("PAYMENT_GATEWAY_ERROR", "Cashfree did not return a payment session");
            }
            return response;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("PAYMENT_GATEWAY_ERROR", "Unable to connect to Cashfree");
        }
    }

    public String getOrderStatus(String orderId) {
        if (!enabled) return "PAID";
        loadCredentialsFromFileIfNeeded();
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new ApiException("PAYMENT_CONFIGURATION_ERROR", "Cashfree credentials are not configured");
        }
        try {
            Map<String, Object> response = restClientBuilder.baseUrl(baseUrl).build()
                    .get()
                    .uri("/orders/{orderId}", orderId)
                    .header("x-client-id", clientId)
                    .header("x-client-secret", clientSecret)
                    .header("x-api-version", apiVersion)
                    .retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {});
            return response == null ? "UNKNOWN" : String.valueOf(response.getOrDefault("order_status", "UNKNOWN"));
        } catch (Exception ex) {
            throw new ApiException("PAYMENT_GATEWAY_ERROR", "Unable to verify the Cashfree order");
        }
    }

    private void loadCredentialsFromFileIfNeeded() {
        if (!clientId.isBlank() && !clientSecret.isBlank()) return;
        try {
            String line = Files.readAllLines(Path.of(credentialsFile)).stream()
                    .map(String::trim).filter(value -> !value.isBlank()).findFirst().orElse("");
            String[] values = line.split(",", 2);
            if (clientId.isBlank() && values.length > 0) clientId = values[0].trim();
            if (clientSecret.isBlank() && values.length > 1) clientSecret = values[1].trim();
        } catch (Exception ignored) {
            // Environment variables remain the supported production configuration.
        }
    }
}
