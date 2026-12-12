package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import com.pharmaguard.api.common.CryptoConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "safety_cases",
        uniqueConstraints = @UniqueConstraint(name = "uk_case_number", columnNames = "case_number"),
        indexes = {
                @Index(name = "idx_case_status", columnList = "case_status"),
                @Index(name = "idx_case_received", columnList = "received_date"),
                @Index(name = "idx_case_drug", columnList = "drug_id")
        }
)
public class SafetyCase extends BaseEntity {

    @Column(name = "case_number", nullable = false, length = 40)
    private String caseNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drug_id", nullable = false)
    private Drug drug;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private Reporter reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private PatientReference patient;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    private LocalDate initialReportDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_status", nullable = false, length = 40)
    private CaseStatus status = CaseStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Seriousness seriousness = Seriousness.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Severity severity = Severity.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CaseOutcome outcome = CaseOutcome.UNKNOWN;

    @Column(length = 60)
    private String caseType;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String narrative;

    @Column(length = 80)
    private String assignedTo;

    @Column(nullable = false)
    private int followUpCount = 0;

    private LocalDate closedDate;

    private Double priorityScore;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String aiSummary;

    @Column(length = 80)
    private String aiModelVersion;

    @Column(length = 80)
    private String aiClassifiedCategory;

    @OneToMany(mappedBy = "safetyCase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("onsetDate ASC")
    private List<AdverseEvent> adverseEvents = new ArrayList<>();

    public void addAdverseEvent(AdverseEvent event) {
        event.setSafetyCase(this);
        this.adverseEvents.add(event);
    }
}
