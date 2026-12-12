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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "case_reviews", indexes = @Index(name = "idx_review_case", columnList = "safety_case_id"))
public class CaseReview extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "safety_case_id", nullable = false)
    private SafetyCase safetyCase;

    @Column(nullable = false, length = 80)
    private String reviewer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReviewDecision decision = ReviewDecision.PENDING;

    @Column(nullable = false, length = 60)
    private String reviewStage;

    @Column(columnDefinition = "text")
    private String comments;
}
