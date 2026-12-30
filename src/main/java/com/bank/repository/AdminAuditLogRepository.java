package com.bank.repository;

import com.bank.model.AdminAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

    List<AdminAuditLog> findTop25ByOrderByCreatedAtDesc();

    List<AdminAuditLog> findTop100ByOrderByCreatedAtDesc();
}
