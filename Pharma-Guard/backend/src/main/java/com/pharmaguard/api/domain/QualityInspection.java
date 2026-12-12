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
@Table(name = "quality_inspections", indexes = @Index(name = "idx_inspection_batch", columnList = "batch_id"))
public class QualityInspection extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private DrugBatch batch;

    @Column(nullable = false)
    private LocalDate inspectionDate;

    @Column(nullable = false, length = 160)
    private String inspectorName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InspectionResult result = InspectionResult.PASS;

    @Column(columnDefinition = "text")
    private String parameters;

    @Column(columnDefinition = "text")
    private String findings;

    @Column(columnDefinition = "text")
    private String correctiveAction;
}
