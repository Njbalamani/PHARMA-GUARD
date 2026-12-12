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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "adverse_events", indexes = @Index(name = "idx_event_case", columnList = "safety_case_id"))
public class AdverseEvent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "safety_case_id", nullable = false)
    private SafetyCase safetyCase;

    @Column(nullable = false, length = 200)
    private String eventTerm;

    @Column(length = 40)
    private String meddraCode;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Severity severity = Severity.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Seriousness seriousness = Seriousness.UNKNOWN;

    private LocalDate onsetDate;

    private LocalDate resolutionDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CaseOutcome outcome = CaseOutcome.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Causality causality = Causality.UNASSESSABLE;

    @Column(length = 300)
    private String actionTaken;
}
