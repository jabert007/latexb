package com.example.app.repository;

import com.example.app.domain.Subscription;
import com.example.app.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    List<Subscription> findByUserOrderByCreatedAtDesc(User user);

    Optional<Subscription> findByPaymentId(String paymentId);

    Optional<Subscription> findByMobileNumber(String mobileNumber);

    List<Subscription> findByEndDateLessThanEqualAndStatusIgnoreCase(LocalDate endDate, String status);

    @Query("SELECT COUNT(s) > 0 FROM Subscription s WHERE s.user = :user AND UPPER(s.status) = 'ACTIVE' AND (s.startDate IS NULL OR s.startDate <= :currentDate) AND (s.endDate IS NULL OR s.endDate > :currentDate)")
    boolean hasActiveSubscription(@Param("user") User user, @Param("currentDate") LocalDate currentDate);
}
