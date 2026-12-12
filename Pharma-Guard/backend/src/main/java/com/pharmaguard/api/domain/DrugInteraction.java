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
        name = "drug_interactions",
        uniqueConstraints = @UniqueConstraint(name = "uk_interaction_pair", columnNames = {"drug_a_id", "drug_b_id"}),
        indexes = @Index(name = "idx_interaction_drug_a", columnList = "drug_a_id")
)
public class DrugInteraction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drug_a_id", nullable = false)
    private Drug drugA;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drug_b_id", nullable = false)
    private Drug drugB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private InteractionSeverity severity = InteractionSeverity.UNKNOWN;

    @Column(columnDefinition = "text")
    private String mechanism;

    @Column(columnDefinition = "text")
    private String evidenceSummary;

    @Column(nullable = false, length = 200)
    private String sourceDataset;

    @Column(length = 500)
    private String sourceReference;

    @Column(nullable = false)
    private boolean validated = false;

    @Column(length = 80)
    private String reviewedBy;

    private Instant reviewedAt;
}
