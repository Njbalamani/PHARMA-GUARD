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
        name = "recall_records",
        uniqueConstraints = @UniqueConstraint(name = "uk_recall_number", columnNames = "recall_number"),
        indexes = @Index(name = "idx_recall_batch", columnList = "batch_id")
)
public class RecallRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private DrugBatch batch;

    @Column(name = "recall_number", nullable = false, length = 40)
    private String recallNumber;

    @Column(nullable = false, columnDefinition = "text")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecallClassification classification = RecallClassification.CLASS_II;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecallStatus status = RecallStatus.INITIATED;

    @Column(nullable = false)
    private LocalDate initiatedAt;

    private LocalDate completedAt;

    @Column(nullable = false)
    private int quantityAffected;

    @Column(nullable = false)
    private int quantityRecovered = 0;

    @Column(length = 160)
    private String regulatoryBody;

    @Column(columnDefinition = "text")
    private String notes;
}
