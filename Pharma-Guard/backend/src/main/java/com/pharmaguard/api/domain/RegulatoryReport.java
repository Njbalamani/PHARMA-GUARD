package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "regulatory_reports",
        uniqueConstraints = @UniqueConstraint(name = "uk_report_number", columnNames = "report_number"),
        indexes = @Index(name = "idx_report_case", columnList = "safety_case_id")
)
public class RegulatoryReport extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "safety_case_id", nullable = false)
    private SafetyCase safetyCase;

    @Column(name = "report_number", nullable = false, length = 40)
    private String reportNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReportType reportType = ReportType.ICSR;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReportStatus status = ReportStatus.DRAFT;

    @Column(nullable = false, length = 160)
    private String regulatoryAuthority;

    private LocalDate dueDate;

    private LocalDate submittedAt;

    @Column(length = 80)
    private String approvedBy;

    @Column(columnDefinition = "text")
    private String contentSummary;

    @Column(nullable = false)
    private int contentVersion = 1;

    @Column(columnDefinition = "text")
    private String notes;
}
