package com.example.backend.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class StockIssueAuditLogResponseDto {
    private Long id;
    private String action;
    private String note;
    private Long createdById;
    private String createdByName;
    private LocalDateTime createdAt;
}
