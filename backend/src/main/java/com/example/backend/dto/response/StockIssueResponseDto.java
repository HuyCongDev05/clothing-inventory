package com.example.backend.dto.response;

import com.example.backend.model.enums.StockIssueStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class StockIssueResponseDto {
    private Long id;
    private String code;
    private LocalDateTime issueDate;
    private String reason;
    private String recipientName;
    private String recipientDepartment;
    private String referenceCode;
    private String note;
    private StockIssueStatus status;
    private Long createdById;
    private String createdByName;
    private Integer totalQuantity;
    private LocalDateTime createdAt;
    private List<StockIssueDetailResponseDto> details;
    private List<StockIssueAuditLogResponseDto> auditLogs;
}
