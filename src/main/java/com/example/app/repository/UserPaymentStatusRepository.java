package com.example.app.repository;

import com.example.app.domain.UserPaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserPaymentStatusRepository extends JpaRepository<UserPaymentStatus, String> {
    Optional<UserPaymentStatus> findByMobileNumber(String mobileNumber);
}
