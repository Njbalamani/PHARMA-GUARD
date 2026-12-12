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

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "batch_movements", indexes = @Index(name = "idx_movement_batch", columnList = "batch_id"))
public class BatchMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private DrugBatch batch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private MovementType movementType;

    @Column(nullable = false, length = 240)
    private String location;

    @Column(length = 160)
    private String custodian;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private int quantity;

    @Column(columnDefinition = "text")
    private String notes;
}
