package com.example.backend.service;

import com.example.backend.dto.request.StockIssueDetailRequestDto;
import com.example.backend.dto.request.StockIssueRequestDto;
import com.example.backend.dto.response.PageResponseDto;
import com.example.backend.dto.response.StockIssueDetailResponseDto;
import com.example.backend.dto.response.StockIssueAuditLogResponseDto;
import com.example.backend.dto.response.StockIssueResponseDto;
import com.example.backend.exception.ErrorCode;
import com.example.backend.exception.InvalidException;
import com.example.backend.model.*;
import com.example.backend.model.enums.StockIssueStatus;
import com.example.backend.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StockIssueService {
    private static final String TRANSACTION_TYPE_OUT = "OUT";

    private final StockIssueRepository stockIssueRepository;
    private final StockIssueDetailRepository detailRepository;
    private final StockIssueAuditLogRepository auditLogRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final CacheService cacheService;

    public PageResponseDto<StockIssueResponseDto> search(String keyword, StockIssueStatus status, Pageable pageable) {
        Specification<StockIssue> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String value = "%" + keyword.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), value),
                        cb.like(cb.lower(root.get("reason")), value)));
            }
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            query.orderBy(cb.desc(root.get("issueDate")));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<StockIssueResponseDto> result = stockIssueRepository.findAll(spec, pageable).map(this::toResponse);
        return PageResponseDto.from(result);
    }

    public StockIssueResponseDto getById(Long id) {
        return toResponse(stockIssueRepository.findById(id)
                .orElseThrow(() -> new InvalidException(ErrorCode.STOCK_ISSUE_NOT_FOUND)));
    }

    @Transactional
    public StockIssueResponseDto create(StockIssueRequestDto request) {
        User user = getCurrentUser();
        StockIssue issue = StockIssue.builder()
                .code(cacheService.generateStockIssueCode())
                .issueDate(request.getIssueDate())
                .reason(request.getReason().trim())
                .recipientName(trimToNull(request.getRecipientName()))
                .recipientDepartment(trimToNull(request.getRecipientDepartment()))
                .referenceCode(trimToNull(request.getReferenceCode()))
                .note(request.getNote())
                .createdBy(user)
                .status(StockIssueStatus.DRAFT)
                .build();
        stockIssueRepository.save(issue);
        issue.setDetails(buildDetails(request.getDetails(), issue));
        detailRepository.saveAll(issue.getDetails());
        addAudit(issue, user, "CREATED", "Tạo phiếu xuất kho");
        return toResponse(issue);
    }

    @Transactional
    public StockIssueResponseDto update(Long id, StockIssueRequestDto request) {
        StockIssue issue = getEntity(id);
        if (issue.getStatus() != StockIssueStatus.DRAFT) {
            throw new InvalidException(ErrorCode.STOCK_ISSUE_CANNOT_BE_MODIFIED);
        }
        issue.setIssueDate(request.getIssueDate());
        issue.setReason(request.getReason().trim());
        issue.setRecipientName(trimToNull(request.getRecipientName()));
        issue.setRecipientDepartment(trimToNull(request.getRecipientDepartment()));
        issue.setReferenceCode(trimToNull(request.getReferenceCode()));
        issue.setNote(request.getNote());
        detailRepository.deleteByStockIssueId(id);
        issue.setDetails(buildDetails(request.getDetails(), issue));
        detailRepository.saveAll(issue.getDetails());
        addAudit(issue, getCurrentUser(), "UPDATED", "Cập nhật nội dung phiếu");
        return toResponse(issue);
    }

    @Transactional
    public StockIssueResponseDto updateStatus(Long id, StockIssueStatus next) {
        StockIssue issue = getEntity(id);
        StockIssueStatus current = issue.getStatus();
        if (current == StockIssueStatus.DRAFT && next == StockIssueStatus.CONFIRMED) {
            confirm(issue);
        } else if (current == StockIssueStatus.DRAFT && next == StockIssueStatus.CANCELLED) {
            issue.setStatus(next);
            addAudit(issue, getCurrentUser(), "CANCELLED", "Hủy phiếu xuất nháp");
        } else {
            throw new InvalidException(ErrorCode.INVALID_STOCK_ISSUE_STATUS_TRANSITION);
        }
        return toResponse(stockIssueRepository.save(issue));
    }

    private void confirm(StockIssue issue) {
        User user = getCurrentUser();
        List<InventoryTransaction> transactions = new ArrayList<>();
        for (StockIssueDetail detail : issue.getDetails()) {
            ProductVariant variant = variantRepository.findByIdForUpdate(detail.getVariant().getId())
                    .orElseThrow(() -> new InvalidException(ErrorCode.VARIANT_NOT_FOUND));
            int before = variant.getQuantityOnHand();
            if (before < detail.getQuantity()) {
                throw new InvalidException(ErrorCode.INSUFFICIENT_STOCK,
                        "Không đủ tồn kho cho SKU " + variant.getSku());
            }
            int after = before - detail.getQuantity();
            variant.setQuantityOnHand(after);
            detail.setQuantityIssued(detail.getQuantity());
            transactions.add(buildInventoryTransaction(variant, detail, TRANSACTION_TYPE_OUT,
                    detail.getQuantity(), before, after, "Xuất kho từ phiếu " + issue.getCode(), user));
        }
        transactionRepository.saveAll(transactions);
        issue.setStatus(StockIssueStatus.CONFIRMED);
        addAudit(issue, user, "CONFIRMED", "Xác nhận xuất kho và trừ tồn");
    }

    private InventoryTransaction buildInventoryTransaction(ProductVariant variant, StockIssueDetail detail,
            String type, int quantity, int before, int after, String note, User user) {
        return InventoryTransaction.builder()
                .variant(variant)
                .stockIssueDetail(detail)
                .transactionType(type)
                .quantity(quantity)
                .quantityBefore(before)
                .quantityAfter(after)
                .note(note)
                .createdBy(user)
                .build();
    }

    private List<StockIssueDetail> buildDetails(List<StockIssueDetailRequestDto> requests, StockIssue issue) {
        List<StockIssueDetail> details = new ArrayList<>();
        Set<Long> variantIds = new HashSet<>();
        for (StockIssueDetailRequestDto request : requests) {
            if (!variantIds.add(request.getVariantId())) {
                throw new InvalidException(ErrorCode.DUPLICATE_STOCK_ISSUE_VARIANT);
            }
            ProductVariant variant = variantRepository.findById(request.getVariantId())
                    .orElseThrow(() -> new InvalidException(ErrorCode.VARIANT_NOT_FOUND));
            details.add(StockIssueDetail.builder().stockIssue(issue).variant(variant)
                    .quantity(request.getQuantity()).build());
        }
        return details;
    }

    private StockIssue getEntity(Long id) {
        return stockIssueRepository.findById(id)
                .orElseThrow(() -> new InvalidException(ErrorCode.STOCK_ISSUE_NOT_FOUND));
    }

    private StockIssueResponseDto toResponse(StockIssue issue) {
        StockIssueResponseDto dto = new StockIssueResponseDto();
        dto.setId(issue.getId());
        dto.setCode(issue.getCode());
        dto.setIssueDate(issue.getIssueDate());
        dto.setReason(issue.getReason());
        dto.setRecipientName(issue.getRecipientName());
        dto.setRecipientDepartment(issue.getRecipientDepartment());
        dto.setReferenceCode(issue.getReferenceCode());
        dto.setNote(issue.getNote());
        dto.setStatus(issue.getStatus());
        dto.setCreatedById(issue.getCreatedBy().getId());
        dto.setCreatedByName(issue.getCreatedBy().getFullName());
        List<StockIssueDetail> details = detailRepository.findByStockIssueId(issue.getId());
        dto.setTotalQuantity(details.stream().mapToInt(StockIssueDetail::getQuantity).sum());
        dto.setCreatedAt(issue.getCreatedAt());
        dto.setDetails(details.stream().map(this::toDetailResponse).toList());
        dto.setAuditLogs(auditLogRepository.findByStockIssueIdOrderByCreatedAtDesc(issue.getId()).stream()
                .map(this::toAuditResponse).toList());
        return dto;
    }

    private StockIssueDetailResponseDto toDetailResponse(StockIssueDetail detail) {
        ProductVariant variant = detail.getVariant();
        StockIssueDetailResponseDto dto = new StockIssueDetailResponseDto();
        dto.setId(detail.getId());
        dto.setVariantId(variant.getId());
        dto.setSku(variant.getSku());
        dto.setProductName(variant.getProduct().getName());
        dto.setOption1Value(variant.getOption1Value());
        dto.setOption2Value(variant.getOption2Value());
        dto.setOption3Value(variant.getOption3Value());
        dto.setQuantity(detail.getQuantity());
        dto.setQuantityIssued(detail.getQuantityIssued());
        return dto;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void addAudit(StockIssue issue, User user, String action, String note) {
        auditLogRepository.save(StockIssueAuditLog.builder()
                .stockIssue(issue)
                .createdBy(user)
                .action(action)
                .note(note)
                .build());
    }

    private StockIssueAuditLogResponseDto toAuditResponse(StockIssueAuditLog log) {
        StockIssueAuditLogResponseDto dto = new StockIssueAuditLogResponseDto();
        dto.setId(log.getId());
        dto.setAction(log.getAction());
        dto.setNote(log.getNote());
        dto.setCreatedById(log.getCreatedBy().getId());
        dto.setCreatedByName(log.getCreatedBy().getFullName());
        dto.setCreatedAt(log.getCreatedAt());
        return dto;
    }

    private User getCurrentUser() {
        String uuid = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUuid(uuid)
                .orElseThrow(() -> new InvalidException(ErrorCode.ACCOUNT_NOT_FOUND));
    }
}
