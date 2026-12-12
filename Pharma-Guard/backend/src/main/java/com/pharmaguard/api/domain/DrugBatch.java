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
        name = "drug_batches",
        uniqueConstraints = @UniqueConstraint(name = "uk_batch_drug_number", columnNames = {"drug_id", "batch_number"}),
        indexes = @Index(name = "idx_batch_expiry", columnList = "expiry_date")
)
public class DrugBatch extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drug_id", nullable = false)
    private Drug drug;

    @Column(name = "batch_number", nullable = false, length = 80)
    private String batchNumber;

    @Column(nullable = false)
    private LocalDate manufacturingDate;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private int quantityManufactured;

    @Column(nullable = false)
    private int quantityAvailable;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BatchStatus status = BatchStatus.MANUFACTURED;

    @Column(length = 200)
    private String manufacturingSite;

    @Column(length = 200)
    private String storageLocation;

    private LocalDate releaseDate;

    @Column(columnDefinition = "text")
    private String notes;
}
