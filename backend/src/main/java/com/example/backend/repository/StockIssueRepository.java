package com.example.backend.repository;

import com.example.backend.model.StockIssue;
import com.example.backend.model.enums.StockIssueStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface StockIssueRepository extends JpaRepository<StockIssue, Long>, JpaSpecificationExecutor<StockIssue> {
    Page<StockIssue> findByStatus(StockIssueStatus status, Pageable pageable);
}
