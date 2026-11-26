package com.example.backend.controller;

import com.example.backend.dto.request.StockIssueRequestDto;
import com.example.backend.dto.request.StockIssueStatusUpdateRequestDto;
import com.example.backend.dto.response.PageResponseDto;
import com.example.backend.dto.response.StockIssueResponseDto;
import com.example.backend.model.enums.StockIssueStatus;
import com.example.backend.service.StockIssueService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/stock-issues")
@RequiredArgsConstructor
@Validated
public class StockIssueController {
    private final StockIssueService stockIssueService;

    @PreAuthorize("hasAuthority('warehouse-staff')")
    @GetMapping
    public ResponseEntity<PageResponseDto<StockIssueResponseDto>> search(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) StockIssueStatus status) {
        return ResponseEntity.ok(stockIssueService.search(keyword, status,
                PageRequest.of(page - 1, 10, Sort.by(Sort.Direction.DESC, "issueDate"))));
    }

    @PreAuthorize("hasAuthority('warehouse-staff')")
    @GetMapping("/{id}")
    public ResponseEntity<StockIssueResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(stockIssueService.getById(id));
    }

    @PreAuthorize("hasAuthority('warehouse-staff')")
    @PostMapping
    public ResponseEntity<StockIssueResponseDto> create(@Valid @RequestBody StockIssueRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockIssueService.create(request));
    }

    @PreAuthorize("hasAuthority('warehouse-staff')")
    @PutMapping("/{id}")
    public ResponseEntity<StockIssueResponseDto> update(@PathVariable Long id,
                                                         @Valid @RequestBody StockIssueRequestDto request) {
        return ResponseEntity.ok(stockIssueService.update(id, request));
    }

    @PreAuthorize("hasAuthority('warehouse-staff')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<StockIssueResponseDto> updateStatus(@PathVariable Long id,
                                                               @Valid @RequestBody StockIssueStatusUpdateRequestDto request) {
        return ResponseEntity.ok(stockIssueService.updateStatus(id, request.getStatus()));
    }
}
