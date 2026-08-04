package com.example.app.repository;

import com.example.app.domain.SubscriptionAudit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionAuditRepository extends JpaRepository<SubscriptionAudit, Long> {
}
