package com.example.backend.dto.request;

import com.example.backend.model.enums.StockIssueStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StockIssueStatusUpdateRequestDto {
    @NotNull(message = "Status cannot be null")
    private StockIssueStatus status;
}
