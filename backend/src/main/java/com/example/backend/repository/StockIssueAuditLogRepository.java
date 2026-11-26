package com.example.backend.repository;

import com.example.backend.model.StockIssueAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockIssueAuditLogRepository extends JpaRepository<StockIssueAuditLog, Long> {
    List<StockIssueAuditLog> findByStockIssueIdOrderByCreatedAtDesc(Long stockIssueId);
}
