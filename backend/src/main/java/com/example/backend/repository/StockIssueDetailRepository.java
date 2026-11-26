package com.example.backend.repository;

import com.example.backend.model.StockIssueDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockIssueDetailRepository extends JpaRepository<StockIssueDetail, Long> {
    List<StockIssueDetail> findByStockIssueId(Long stockIssueId);
    void deleteByStockIssueId(Long stockIssueId);
}
