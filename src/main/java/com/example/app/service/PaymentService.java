package com.example.app.service;

import com.example.app.domain.AppConfig;
import com.example.app.domain.Payment;
import com.example.app.domain.Subscription;
import com.example.app.domain.User;
import com.example.app.dto.ApiResponse;
import com.example.app.dto.PaymentRequest;
import com.example.app.dto.PaymentVerifyRequest;
import com.example.app.dto.PaymentAdminVerificationRequest;
import com.example.app.dto.SmsStatusUpdateRequest;
import com.example.app.repository.AppConfigRepository;
import com.example.app.repository.PaymentRepository;
import com.example.app.repository.SubscriptionRepository;
import com.example.app.repository.UserPaymentStatusRepository;
import com.example.app.domain.UserPaymentStatus;
import com.example.app.domain.SubscriptionAudit;
import com.example.app.repository.SubscriptionAuditRepository;
import com.example.app.service.RubberPriceService;
import com.example.app.exception.ApiException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final AppConfigRepository appConfigRepository;
    private final UserPaymentStatusRepository userPaymentStatusRepository;
    private final SubscriptionAuditRepository subscriptionAuditRepository;
    private final RubberPriceService rubberPriceService;
    private final CashfreePaymentClient cashfreePaymentClient;

    @Transactional(readOnly = true)
    public Map<String, Object> getPlanDetails(User user) {
        String planName = "Monthly Standard Subscription";

        BigDecimal price = appConfigRepository.findByConfigKey("MONTHLY_PRICE")
                .map(AppConfig::getConfigValue)
                .map(BigDecimal::new)
                .orElse(new BigDecimal("10.00"));

        Map<String, Object> details = new HashMap<>();
        details.put("isFirstMonth", false);
        details.put("planName", planName);
        details.put("amount", price);
        details.put("currency", "INR");
        details.put("validityDays", 30);
        return details;
    }

    @Transactional
    public Map<String, Object> getPlanForUser(User user, String detail) {
        Map<String, Object> result = new HashMap<>(getPlanDetails(user));
        Subscription subscription = subscriptionRepository.findByMobileNumber(user.getMobileNumber()).orElse(null);

        if (subscription == null) {
            result.put("mobileNumber", user.getMobileNumber());
            result.put("subscriptionStatus", "NONE");
            result.put("subscriptionMessage", "No subscription exists");
            result.put("smsStatus", "INACTIVE");
            result.put("startDate", null);
            result.put("endDate", null);
            return result;
        }

        String status = normalizeSubscriptionStatus(subscription.getStatus());
        result.put("mobileNumber", user.getMobileNumber());
        result.put("subscriptionId", subscription.getId());
        result.put("subscriptionStatus", status);
        result.put("smsStatus", subscription.getSmsStatus());
        result.put("startDate", subscription.getStartDate());
        result.put("endDate", subscription.getEndDate());

        if ("ACTIVE".equals(status)) {
            List<?> prices = rubberPriceService.getTodayPrices(user);
            result.put("subscriptionMessage", "Subscription active; today's rubber price returned");
            result.put("prices", prices);
        } else if ("PENDING".equals(status)) {
            result.put("subscriptionMessage", "Subscription is pending approval by admin");
        } else if ("EXPIRED".equals(status)) {
            result.put("subscriptionMessage", "Subscription has expired; please create a new subscription");
        } else if ("FAILED".equals(status)) {
            result.put("subscriptionMessage", "Subscription payment failed");
        }
        return result;
    }

    private String normalizeSubscriptionStatus(String status) {
        if (status == null) return "NONE";
        return switch (status.toUpperCase()) {
            case "P", "PENDING" -> "PENDING";
            case "S", "ACTIVE", "SUCCESS" -> "ACTIVE";
            case "F", "FAILED" -> "FAILED";
            case "EXPIRED" -> "EXPIRED";
            default -> status.toUpperCase();
        };
    }

    @Transactional
    public Map<String, Object> createOrder(User user, PaymentRequest request) {
        Subscription existingSubscription = subscriptionRepository.findByMobileNumber(user.getMobileNumber()).orElse(null);
        if (existingSubscription != null && ("PENDING".equalsIgnoreCase(existingSubscription.getStatus())
                || "ACTIVE".equalsIgnoreCase(existingSubscription.getStatus()))) {
            return existingOrderResponse(existingSubscription);
        }
        Map<String, Object> plan = getPlanDetails(user);
        BigDecimal amount = (BigDecimal) plan.get("amount");
        String planName = (String) plan.get("planName");

        String gateway = "CASHFREE";
        String customerMobile = request != null && request.getMobileNumber() != null
                && !request.getMobileNumber().isBlank()
                ? request.getMobileNumber().trim() : user.getMobileNumber();
        if (user.getMobileNumber() == null || user.getMobileNumber().isBlank()) {
            throw new ApiException("CUSTOMER_MOBILE_REQUIRED",
                    "The logged-in user does not have a mobile number", HttpStatus.BAD_REQUEST);
        }
        if (!Objects.equals(user.getMobileNumber(), customerMobile)) {
            throw new ApiException("CUSTOMER_MOBILE_MISMATCH",
                    "Customer mobile number must match the logged-in user", HttpStatus.BAD_REQUEST);
        }
        String gatewayPaymentId = "ORDER_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        Map<String, Object> cashfreeOrder = cashfreePaymentClient.createOrder(
                gatewayPaymentId, amount, user.getName(), customerMobile);

        Payment payment = Payment.builder()
                .user(user)
                .gateway(gateway)
                .gatewayPaymentId(gatewayPaymentId)
                .gatewaySessionId((String) cashfreeOrder.get("payment_session_id"))
                .amount(amount)
                .status("P")
                .paymentDate(LocalDateTime.now())
                .remarks("Order created for " + planName)
                .build();

        paymentRepository.save(payment);
        savePaymentStatus(user, "P");

        boolean newSubscription = subscriptionRepository.findByMobileNumber(user.getMobileNumber()).isEmpty();
        Subscription pendingSubscription = subscriptionRepository.findByMobileNumber(user.getMobileNumber())
                .orElseGet(() -> Subscription.builder().user(user).mobileNumber(user.getMobileNumber()).build());
        pendingSubscription.setUser(user);
        pendingSubscription.setMobileNumber(user.getMobileNumber());
        pendingSubscription.setPlanName(planName);
        pendingSubscription.setAmount(amount);
        pendingSubscription.setStartDate(null);
        pendingSubscription.setEndDate(null);
        pendingSubscription.setStatus("PENDING");
        pendingSubscription.setSmsStatus("PENDING");
        pendingSubscription.setPaymentId(gatewayPaymentId);
        subscriptionRepository.save(pendingSubscription);
        saveSubscriptionAudit(pendingSubscription, newSubscription ? "CREATED" : "UPDATED");

        Map<String, Object> orderResponse = new HashMap<>();
        orderResponse.put("orderId", gatewayPaymentId);
        orderResponse.put("amount", amount);
        orderResponse.put("currency", "INR");
        orderResponse.put("planName", planName);
        orderResponse.put("gateway", gateway);
        orderResponse.put("customerMobile", customerMobile);
        orderResponse.put("paymentSessionId", cashfreeOrder.get("payment_session_id"));
        orderResponse.put("cashfreeOrderId", cashfreeOrder.getOrDefault("cf_order_id", gatewayPaymentId));
        orderResponse.put("subscriptionId", pendingSubscription.getId());
        orderResponse.put("subscriptionStatus", pendingSubscription.getStatus());
        return orderResponse;
    }

    private Map<String, Object> existingOrderResponse(Subscription subscription) {
        Map<String, Object> response = new HashMap<>();
        response.put("orderId", subscription.getPaymentId());
        response.put("subscriptionId", subscription.getId());
        response.put("subscriptionStatus", subscription.getStatus());
        response.put("planName", subscription.getPlanName());
        response.put("amount", subscription.getAmount());
        response.put("existingOrder", true);
        response.put("message", "Order already exists; current subscription status returned");
        return response;
    }

    /** Records a customer-submitted manual payment. Approval is deliberately separate. */
    @Transactional
    public Map<String, Object> submitPayment(User user, com.example.app.dto.ManualPaymentRequest request) {
        Payment existingPayment = paymentRepository.findByGatewayPaymentId(request.getTransactionRef()).orElse(null);
        if (existingPayment != null && existingPayment.getUser().getId().equals(user.getId())) {
            savePaymentStatus(user, "P");
            return Map.of("paymentReference", existingPayment.getGatewayPaymentId(),
                    "status", existingPayment.getStatus(), "gateway", existingPayment.getGateway());
        }
        Payment payment = Payment.builder()
                .user(user).gateway("MANUAL")
                .gatewayPaymentId(request.getTransactionRef())
                .amount((BigDecimal) getPlanDetails(user).get("amount"))
                .status("P")
                .paymentDate(LocalDateTime.now())
                .remarks(request.getRemarks())
                .build();
        paymentRepository.save(payment);
        savePaymentStatus(user, "P");
        return Map.of("paymentReference", payment.getGatewayPaymentId(), "status", payment.getStatus());
    }

    @Transactional
    public ApiResponse<Map<String, Object>> approvePayment(User user, String reference) {
        return verifyPayment(new PaymentAdminVerificationRequest(reference, "S", "Approved"));
    }

    /** Admin decision: S=success, P=pending, F=failed. */
    @Transactional
    public ApiResponse<Map<String, Object>> verifyPayment(PaymentAdminVerificationRequest request) {
        Payment payment = paymentRepository.findByGatewayPaymentId(request.getPaymentReference())
                .orElseThrow(() -> new ApiException("PAYMENT_NOT_FOUND", "Payment reference was not found", HttpStatus.NOT_FOUND));
        String status = request.getStatus().toUpperCase();
        payment.setStatus(status);
        payment.setPaymentDate(LocalDateTime.now());
        if (request.getRemarks() != null) payment.setRemarks(request.getRemarks());
        paymentRepository.save(payment);
        savePaymentStatus(payment.getUser(), status);

        Map<String, Object> result = new HashMap<>();
        result.put("paymentReference", payment.getGatewayPaymentId());
        result.put("mobileNumber", payment.getUser().getMobileNumber());
        result.put("status", status);
        Subscription subscription = subscriptionRepository.findByMobileNumber(payment.getUser().getMobileNumber()).orElse(null);
        String subscriptionStatus = subscription == null ? "NONE" : normalizeSubscriptionStatus(subscription.getStatus());
        boolean subscriptionActive = "ACTIVE".equals(subscriptionStatus);
        result.put("subscriptionId", subscription == null ? null : subscription.getId());
        result.put("subscriptionStatus", subscriptionStatus);
        result.put("rubberPriceEnabled", subscriptionActive);
        result.put("smsAlertEnabled", subscriptionActive);
        String message = switch (status) {
            case "P" -> "Order is pending approval";
            case "S" -> subscriptionActive ? "Payment verified; subscription is active" : "Payment verified; subscription status unchanged";
            case "F" -> "Order payment failed";
            default -> "Payment status updated";
        };
        return ApiResponse.success(message, result);
    }

    @Transactional
    public ApiResponse<Map<String, Object>> verifyAndActivateSubscription(User user, PaymentVerifyRequest request) {
        Payment payment = paymentRepository.findByGatewayPaymentId(request.getGatewayPaymentId())
                .orElseGet(() -> {
                    Map<String, Object> plan = getPlanDetails(user);
                    return Payment.builder()
                            .user(user)
                            .gateway("MOCK_UPI")
                            .gatewayPaymentId(request.getGatewayPaymentId())
                            .amount((BigDecimal) plan.get("amount"))
                            .status("P")
                            .paymentDate(LocalDateTime.now())
                            .build();
                });

        if ("CASHFREE".equalsIgnoreCase(payment.getGateway())) {
            String cashfreeStatus = cashfreePaymentClient.getOrderStatus(payment.getGatewayPaymentId());
            if (!"PAID".equalsIgnoreCase(cashfreeStatus)) {
                payment.setStatus("P");
                payment.setRemarks("Cashfree order status: " + cashfreeStatus);
                paymentRepository.save(payment);
                return ApiResponse.success("Payment is pending confirmation from Cashfree",
                        Map.of("paymentReference", payment.getGatewayPaymentId(), "status", "P",
                                "gatewayStatus", cashfreeStatus));
            }
        }

        payment.setStatus("S");
        payment.setPaymentDate(LocalDateTime.now());
        if (request.getRemarks() != null) {
            payment.setRemarks(request.getRemarks());
        }
        paymentRepository.save(payment);
        savePaymentStatus(user, "S");

        Map<String, Object> plan = getPlanDetails(user);
        String planName = (String) plan.get("planName");

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(30);

        Subscription subscription = createSubscription(user, payment);

        Map<String, Object> resultData = new HashMap<>();
        resultData.put("subscriptionId", subscription.getId());
        resultData.put("planName", subscription.getPlanName());
        resultData.put("amountPaid", subscription.getAmount());
        resultData.put("startDate", subscription.getStartDate());
        resultData.put("endDate", subscription.getEndDate());
        resultData.put("status", subscription.getStatus());
        resultData.put("smsStatus", subscription.getSmsStatus());
        resultData.put("rubberPriceEnabled", "ACTIVE".equalsIgnoreCase(subscription.getStatus()));
        resultData.put("smsAlertEnabled", "ACTIVE".equalsIgnoreCase(subscription.getSmsStatus()));

        return ApiResponse.success("Subscription activated successfully for ₹" + subscription.getAmount(), resultData);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPaymentStatus(User user) {
        UserPaymentStatus status = userPaymentStatusRepository.findByMobileNumber(user.getMobileNumber()).orElse(null);
        boolean paid = status != null && "S".equals(status.getStatus());
        return Map.of("mobileNumber", user.getMobileNumber(), "paymentReceived", paid,
                "status", status == null ? "P" : status.getStatus(),
                "smsAlertEnabled", status != null && Boolean.TRUE.equals(status.getSmsAlertEnabled()),
                "subscribed", subscriptionRepository.hasActiveSubscription(user, LocalDate.now()));
    }

    @Transactional
    public Map<String, Object> updateSmsStatus(User user, SmsStatusUpdateRequest request) {
        Subscription subscription = subscriptionRepository.findByMobileNumber(user.getMobileNumber())
                .orElseThrow(() -> new ApiException("SUBSCRIPTION_NOT_FOUND", "No subscription exists", HttpStatus.NOT_FOUND));
        String smsStatus = request.getSmsStatus().toUpperCase();
        subscription.setSmsStatus(smsStatus);
        Subscription saved = subscriptionRepository.save(subscription);
        saveSubscriptionAudit(saved, "SMS_STATUS_UPDATED");
        return Map.of("mobileNumber", saved.getMobileNumber(), "subscriptionId", saved.getId(),
                "subscriptionStatus", saved.getStatus(), "smsStatus", saved.getSmsStatus());
    }

    private void savePaymentStatus(User user, String paymentStatus) {
        UserPaymentStatus status = userPaymentStatusRepository.findByMobileNumber(user.getMobileNumber())
                .orElseGet(() -> UserPaymentStatus.builder().mobileNumber(user.getMobileNumber()).build());
        boolean received = "S".equals(paymentStatus);
        status.setPaymentReceived(received);
        status.setStatus(paymentStatus);
        status.setSmsAlertEnabled(received);
        userPaymentStatusRepository.save(status);
    }

    private Subscription createSubscription(User user, Payment payment) {
        Map<String, Object> plan = getPlanDetails(user);
        Subscription subscription = subscriptionRepository.findByPaymentId(payment.getGatewayPaymentId())
                .or(() -> subscriptionRepository.findByMobileNumber(user.getMobileNumber()))
                .orElseGet(() -> Subscription.builder().user(user).mobileNumber(user.getMobileNumber()).paymentId(payment.getGatewayPaymentId()).build());
        subscription.setUser(user);
        subscription.setMobileNumber(user.getMobileNumber());
        subscription.setPlanName((String) plan.get("planName"));
        subscription.setAmount(payment.getAmount());
        subscription.setStartDate(LocalDate.now());
        subscription.setEndDate(LocalDate.now().plusDays(30));
        subscription.setStatus("ACTIVE");
        subscription.setSmsStatus("ACTIVE");
        Subscription saved = subscriptionRepository.save(subscription);
        saveSubscriptionAudit(saved, "ACTIVE");
        return saved;
    }

    private void saveSubscriptionAudit(Subscription subscription, String event) {
        subscriptionAuditRepository.save(SubscriptionAudit.builder()
                .mobileNumber(subscription.getMobileNumber())
                .subscriptionId(subscription.getId())
                .paymentId(subscription.getPaymentId())
                .event(event)
                .status(subscription.getStatus())
                .amount(subscription.getAmount())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .build());
    }

    private ApiResponse<Map<String, Object>> subscriptionResponse(Subscription subscription, String message) {
        Map<String, Object> data = new HashMap<>();
        data.put("subscriptionId", subscription.getId()); data.put("status", subscription.getStatus());
        data.put("amountPaid", subscription.getAmount()); data.put("startDate", subscription.getStartDate());
        data.put("endDate", subscription.getEndDate()); data.put("planName", subscription.getPlanName());
        return ApiResponse.success(message, data);
    }
}
