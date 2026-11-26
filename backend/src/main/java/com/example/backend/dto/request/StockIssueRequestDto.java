package com.example.backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class StockIssueRequestDto {
    @NotNull(message = "Issue date cannot be null")
    private LocalDateTime issueDate;

    @NotNull(message = "Reason cannot be null")
    private String reason;

    private String recipientName;

    private String recipientDepartment;

    private String referenceCode;

    private String note;

    @NotEmpty(message = "Details cannot be empty")
    @Valid
    private List<StockIssueDetailRequestDto> details;
}
