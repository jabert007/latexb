package com.example.app.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "subscription", uniqueConstraints = @UniqueConstraint(name = "uk_subscription_mobile", columnNames = "mobile_number"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "mobile_number", length = 15)
    private String mobileNumber;

    @Column(name = "plan_name", length = 50)
    private String planName;

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(length = 20)
    private String status;

    @Column(name = "sms_status", length = 20, insertable = true, updatable = true)
    @Builder.Default
    private String smsStatus = "INACTIVE";

    @Column(name = "payment_id", length = 100)
    private String paymentId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        copyMobileNumberFromUser();
    }

    @PreUpdate
    protected void onUpdate() {
        copyMobileNumberFromUser();
    }

    private void copyMobileNumberFromUser() {
        if (this.user != null && (this.mobileNumber == null || this.mobileNumber.isBlank())) {
            this.mobileNumber = this.user.getMobileNumber();
        }
    }
}
