package com.example.app.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** One row per mobile number used by the subscription screen. */
@Entity
@Table(name = "user_payment_status", uniqueConstraints = @UniqueConstraint(name = "uk_payment_status_mobile", columnNames = "mobile_number"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPaymentStatus {
    @Id
    @Column(name = "mobile_number", nullable = false, length = 15)
    private String mobileNumber;

    @Builder.Default
    @Column(name = "payment_received", nullable = false)
    private Boolean paymentReceived = false;

    @Column(length = 10, nullable = false)
    @Builder.Default
    private String status = "P";

    @Column(name = "sms_alert_enabled", nullable = false)
    @Builder.Default
    private Boolean smsAlertEnabled = false;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void touch() { updatedAt = LocalDateTime.now(); }
}
