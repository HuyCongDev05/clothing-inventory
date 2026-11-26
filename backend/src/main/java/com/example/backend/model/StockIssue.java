package com.example.backend.model;

import com.example.backend.model.enums.StockIssueStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "stock_issues")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockIssue {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "issue_date", nullable = false)
    private LocalDateTime issueDate;

    @Column(nullable = false, length = 30)
    private String reason;

    @Column(name = "recipient_name", length = 150)
    private String recipientName;

    @Column(name = "recipient_department", length = 150)
    private String recipientDepartment;

    @Column(name = "reference_code", length = 100)
    private String referenceCode;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StockIssueStatus status = StockIssueStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "stockIssue", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<StockIssueDetail> details = new ArrayList<>();

    @OneToMany(mappedBy = "stockIssue", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<StockIssueAuditLog> auditLogs = new ArrayList<>();
}
