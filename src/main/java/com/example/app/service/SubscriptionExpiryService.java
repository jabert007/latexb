package com.example.app.service;

import com.example.app.domain.Subscription;
import com.example.app.domain.SubscriptionAudit;
import com.example.app.repository.SubscriptionAuditRepository;
import com.example.app.repository.SubscriptionRepository;
import com.example.app.repository.UserPaymentStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubscriptionExpiryService {
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionAuditRepository auditRepository;
    private final UserPaymentStatusRepository paymentStatusRepository;

    @Scheduled(
            fixedDelayString = "${app.subscription.expiry-check-ms:60000}",
            initialDelayString = "${app.subscription.expiry-initial-delay-ms:10000}")
    @Transactional
    public void removeExpiredSubscriptions() {
        List<Subscription> expired = subscriptionRepository
                .findByEndDateLessThanEqualAndStatusIgnoreCase(LocalDate.now(), "ACTIVE");
        for (Subscription subscription : expired) {
            auditRepository.save(SubscriptionAudit.builder()
                    .mobileNumber(subscription.getMobileNumber())
                    .subscriptionId(subscription.getId())
                    .paymentId(subscription.getPaymentId())
                    .event("EXPIRED")
                    .status("EXPIRED")
                    .amount(subscription.getAmount())
                    .startDate(subscription.getStartDate())
                    .endDate(subscription.getEndDate())
                    .build());
            subscription.setStatus("EXPIRED");
            subscription.setSmsStatus("INACTIVE");
            subscriptionRepository.save(subscription);
            paymentStatusRepository.findByMobileNumber(subscription.getMobileNumber()).ifPresent(status -> {
                status.setPaymentReceived(false);
                status.setStatus("P");
                status.setSmsAlertEnabled(false);
                paymentStatusRepository.save(status);
            });
        }
    }
}
