package com.example.app.domain;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Append-only history of subscription state changes. */
@Entity
@Table(name = "subscription_audit")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SubscriptionAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mobile_number", nullable = false, length = 15)
    private String mobileNumber;
    @Column(name = "subscription_id")
    private Long subscriptionId;
    @Column(name = "payment_id", length = 100)
    private String paymentId;
    @Column(length = 30, nullable = false)
    private String event;
    @Column(length = 20, nullable = false)
    private String status;
    @Column(precision = 10, scale = 2)
    private BigDecimal amount;
    @Column(name = "start_date")
    private LocalDate startDate;
    @Column(name = "end_date")
    private LocalDate endDate;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }
}
