package com.example.app.repository;

import com.example.app.domain.Payment;
import com.example.app.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByUserOrderByCreatedAtDesc(User user);

    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);

    boolean existsByUserAndStatus(User user, String status);
}
