package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.BatchMovement;
import com.pharmaguard.api.domain.BatchStatus;
import com.pharmaguard.api.domain.DrugBatch;
import com.pharmaguard.api.domain.InspectionResult;
import com.pharmaguard.api.domain.MovementType;
import com.pharmaguard.api.domain.QualityInspection;
import com.pharmaguard.api.domain.RecallClassification;
import com.pharmaguard.api.domain.RecallRecord;
import com.pharmaguard.api.domain.RecallStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class BatchDtos {

    private BatchDtos() {
    }

    public record BatchSummary(
            UUID id,
            String batchNumber,
            UUID drugId,
            String drugName,
            LocalDate manufacturingDate,
            LocalDate expiryDate,
            int quantityManufactured,
            int quantityAvailable,
            String status,
            String storageLocation,
            boolean expired
    ) {
        public static BatchSummary from(DrugBatch batch) {
            return new BatchSummary(
                    batch.getId(), batch.getBatchNumber(), batch.getDrug().getId(), batch.getDrug().getName(),
                    batch.getManufacturingDate(), batch.getExpiryDate(), batch.getQuantityManufactured(),
                    batch.getQuantityAvailable(), batch.getStatus().name(), batch.getStorageLocation(),
                    batch.getExpiryDate().isBefore(LocalDate.now())
            );
        }
    }

    public record MovementView(
            UUID id,
            String movementType,
            String location,
            String custodian,
            Instant occurredAt,
            int quantity,
            String notes
    ) {
        public static MovementView from(BatchMovement movement) {
            return new MovementView(
                    movement.getId(), movement.getMovementType().name(), movement.getLocation(),
                    movement.getCustodian(), movement.getOccurredAt(), movement.getQuantity(), movement.getNotes()
            );
        }
    }

    public record InspectionView(
            UUID id,
            LocalDate inspectionDate,
            String inspectorName,
            String result,
            String parameters,
            String findings,
            String correctiveAction
    ) {
        public static InspectionView from(QualityInspection inspection) {
            return new InspectionView(
                    inspection.getId(), inspection.getInspectionDate(), inspection.getInspectorName(),
                    inspection.getResult().name(), inspection.getParameters(), inspection.getFindings(),
                    inspection.getCorrectiveAction()
            );
        }
    }

    public record RecallView(
            UUID id,
            String recallNumber,
            String reason,
            String classification,
            String status,
            LocalDate initiatedAt,
            LocalDate completedAt,
            int quantityAffected,
            int quantityRecovered,
            String regulatoryBody,
            String notes
    ) {
        public static RecallView from(RecallRecord recall) {
            return new RecallView(
                    recall.getId(), recall.getRecallNumber(), recall.getReason(), recall.getClassification().name(),
                    recall.getStatus().name(), recall.getInitiatedAt(), recall.getCompletedAt(),
                    recall.getQuantityAffected(), recall.getQuantityRecovered(), recall.getRegulatoryBody(),
                    recall.getNotes()
            );
        }
    }

    public record TraceEvent(
            String type,
            String title,
            String detail,
            Instant occurredAt,
            String status
    ) {
    }

    public record BatchDetail(
            UUID id,
            String batchNumber,
            UUID drugId,
            String drugName,
            String drugCode,
            String manufacturingSite,
            LocalDate manufacturingDate,
            LocalDate expiryDate,
            LocalDate releaseDate,
            int quantityManufactured,
            int quantityAvailable,
            String status,
            String storageLocation,
            String notes,
            boolean expired,
            Instant createdAt,
            List<MovementView> movements,
            List<InspectionView> inspections,
            List<RecallView> recalls,
            List<TraceEvent> trace
    ) {
        public static BatchDetail from(
                DrugBatch batch,
                List<BatchMovement> movements,
                List<QualityInspection> inspections,
                List<RecallRecord> recalls,
                List<TraceEvent> trace
        ) {
            return new BatchDetail(
                    batch.getId(), batch.getBatchNumber(), batch.getDrug().getId(), batch.getDrug().getName(),
                    batch.getDrug().getDrugCode(), batch.getManufacturingSite(), batch.getManufacturingDate(),
                    batch.getExpiryDate(), batch.getReleaseDate(), batch.getQuantityManufactured(),
                    batch.getQuantityAvailable(), batch.getStatus().name(), batch.getStorageLocation(),
                    batch.getNotes(), batch.getExpiryDate().isBefore(LocalDate.now()), batch.getCreatedAt(),
                    movements.stream().map(MovementView::from).toList(),
                    inspections.stream().map(InspectionView::from).toList(),
                    recalls.stream().map(RecallView::from).toList(),
                    trace
            );
        }
    }

    public record CreateBatchRequest(
            @NotNull UUID drugId,
            @NotBlank @Size(max = 80) String batchNumber,
            @NotNull LocalDate manufacturingDate,
            @NotNull LocalDate expiryDate,
            @Positive int quantityManufactured,
            @Positive int quantityAvailable,
            @Size(max = 200) String manufacturingSite,
            @Size(max = 200) String storageLocation,
            LocalDate releaseDate,
            String notes
    ) {
    }

    public record MovementRequest(
            @NotNull MovementType movementType,
            @NotBlank @Size(max = 240) String location,
            @Size(max = 160) String custodian,
            @NotNull Instant occurredAt,
            @Min(0) int quantity,
            String notes
    ) {
    }

    public record InspectionRequest(
            @NotNull LocalDate inspectionDate,
            @NotBlank @Size(max = 160) String inspectorName,
            @NotNull InspectionResult result,
            String parameters,
            String findings,
            String correctiveAction
    ) {
    }

    public record RecallRequest(
            @NotBlank String reason,
            @NotNull RecallClassification classification,
            @NotNull LocalDate initiatedAt,
            @Positive int quantityAffected,
            @Size(max = 160) String regulatoryBody,
            String notes
    ) {
    }

    public record UpdateBatchStatusRequest(@NotNull BatchStatus status) {
    }

    public record UpdateRecallStatusRequest(
            @NotNull RecallStatus status,
            Integer quantityRecovered
    ) {
    }
}
