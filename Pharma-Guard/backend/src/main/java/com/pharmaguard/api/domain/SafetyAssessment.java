package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "safety_assessments", indexes = @Index(name = "idx_assessment_case", columnList = "safety_case_id"))
public class SafetyAssessment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "safety_case_id", nullable = false)
    private SafetyCase safetyCase;

    @Column(nullable = false, length = 60)
    private String assessmentType;

    @Column(nullable = false, length = 200)
    private String conclusion;

    @Column(columnDefinition = "text")
    private String rationale;

    @Column(length = 80)
    private String assessedBy;

    @Column(nullable = false)
    private Instant assessedAt = Instant.now();
}
