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

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "safety_signals",
        uniqueConstraints = @UniqueConstraint(name = "uk_signal_code", columnNames = "signal_code"),
        indexes = @Index(name = "idx_signal_status", columnList = "status")
)
public class SafetySignal extends BaseEntity {

    @Column(name = "signal_code", nullable = false, length = 40)
    private String signalCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_id")
    private Drug drug;

    @Column(nullable = false, length = 240)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, length = 60)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SignalStatus status = SignalStatus.NEW;

    @Column(nullable = false)
    private int caseCount = 0;

    private Double prr;

    private Double chiSquare;

    private Instant detectedAt = Instant.now();

    @Column(length = 80)
    private String reviewedBy;

    @Column(columnDefinition = "text")
    private String explanation;

    @Column(nullable = false)
    private boolean aiGenerated = false;

    @Column(length = 80)
    private String aiModelVersion;

    @Column(columnDefinition = "text")
    private String notes;
}
