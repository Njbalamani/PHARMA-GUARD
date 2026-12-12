package com.pharmaguard.api.service;

import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.domain.BatchMovement;
import com.pharmaguard.api.domain.BatchStatus;
import com.pharmaguard.api.domain.DrugBatch;
import com.pharmaguard.api.domain.MovementType;
import com.pharmaguard.api.domain.QualityInspection;
import com.pharmaguard.api.domain.RecallRecord;
import com.pharmaguard.api.domain.RecallStatus;
import com.pharmaguard.api.dto.BatchDtos;
import com.pharmaguard.api.repo.BatchMovementRepository;
import com.pharmaguard.api.repo.DrugBatchRepository;
import com.pharmaguard.api.repo.QualityInspectionRepository;
import com.pharmaguard.api.repo.RecallRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class BatchService {

    private final DrugBatchRepository batchRepository;
    private final BatchMovementRepository movementRepository;
    private final QualityInspectionRepository inspectionRepository;
    private final RecallRecordRepository recallRepository;
    private final DrugService drugService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<BatchDtos.BatchSummary> search(String q, BatchStatus status, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return batchRepository.search(query, status, pageable).map(BatchDtos.BatchSummary::from);
    }

    @Transactional(readOnly = true)
    public BatchDtos.BatchDetail get(UUID id) {
        DrugBatch batch = requireBatch(id);
        List<BatchMovement> movements = movementRepository.findByBatchIdOrderByOccurredAtAsc(id);
        List<QualityInspection> inspections = inspectionRepository.findByBatchIdOrderByInspectionDateDesc(id);
        List<RecallRecord> recalls = recallRepository.findByBatchIdOrderByInitiatedAtDesc(id);
        return BatchDtos.BatchDetail.from(batch, movements, inspections, recalls, buildTrace(batch, movements, inspections, recalls));
    }

    @Transactional
    public BatchDtos.BatchDetail create(BatchDtos.CreateBatchRequest request, String actor) {
        if (!request.expiryDate().isAfter(request.manufacturingDate())) {
            throw new BusinessRuleException("Expiry date must be after the manufacturing date");
        }
        if (request.quantityAvailable() > request.quantityManufactured()) {
            throw new BusinessRuleException("Available quantity cannot exceed manufactured quantity");
        }
        if (batchRepository.existsByDrugIdAndBatchNumberIgnoreCase(request.drugId(), request.batchNumber())) {
            throw new BusinessRuleException("This batch number already exists for the selected drug");
        }
        DrugBatch batch = new DrugBatch();
        batch.setDrug(drugService.requireDrug(request.drugId()));
        batch.setBatchNumber(request.batchNumber().trim());
        batch.setManufacturingDate(request.manufacturingDate());
        batch.setExpiryDate(request.expiryDate());
        batch.setQuantityManufactured(request.quantityManufactured());
        batch.setQuantityAvailable(request.quantityAvailable());
        batch.setManufacturingSite(request.manufacturingSite());
        batch.setStorageLocation(request.storageLocation());
        batch.setReleaseDate(request.releaseDate());
        batch.setNotes(request.notes());
        batch.setStatus(BatchStatus.MANUFACTURED);
        DrugBatch saved = batchRepository.save(batch);

        BatchMovement movement = new BatchMovement();
        movement.setBatch(saved);
        movement.setMovementType(MovementType.MANUFACTURED);
        movement.setLocation(request.manufacturingSite() == null ? "Manufacturing site" : request.manufacturingSite());
        movement.setCustodian(actor);
        movement.setOccurredAt(saved.getCreatedAt());
        movement.setQuantity(request.quantityManufactured());
        movement.setNotes("Initial batch registration");
        movementRepository.save(movement);

        auditService.record("BATCH_CREATED", "DrugBatch", saved.getId().toString(),
                "Created batch " + saved.getBatchNumber() + " for " + saved.getDrug().getDrugCode());
        return get(saved.getId());
    }

    @Transactional
    public BatchDtos.BatchDetail updateStatus(UUID id, BatchStatus status) {
        DrugBatch batch = requireBatch(id);
        if (batch.getStatus() == BatchStatus.RECALLED && status != BatchStatus.RECALLED) {
            throw new BusinessRuleException("A recalled batch cannot be moved to another status");
        }
        batch.setStatus(status);
        batchRepository.save(batch);
        auditService.record("BATCH_STATUS_CHANGED", "DrugBatch", id.toString(),
                "Batch " + batch.getBatchNumber() + " status set to " + status);
        return get(id);
    }

    @Transactional
    public BatchDtos.BatchDetail addMovement(UUID id, BatchDtos.MovementRequest request, String actor) {
        DrugBatch batch = requireBatch(id);
        if (batch.getStatus() == BatchStatus.RECALLED) {
            throw new BusinessRuleException("Movements cannot be recorded for a recalled batch");
        }
        BatchMovement movement = new BatchMovement();
        movement.setBatch(batch);
        movement.setMovementType(request.movementType());
        movement.setLocation(request.location());
        movement.setCustodian(request.custodian() == null ? actor : request.custodian());
        movement.setOccurredAt(request.occurredAt());
        movement.setQuantity(request.quantity());
        movement.setNotes(request.notes());
        movementRepository.save(movement);

        if (request.movementType() == MovementType.DISTRIBUTION) {
            if (request.quantity() > batch.getQuantityAvailable()) {
                throw new BusinessRuleException("Distribution quantity exceeds available stock");
            }
            batch.setQuantityAvailable(batch.getQuantityAvailable() - request.quantity());
            batch.setStatus(BatchStatus.DISTRIBUTED);
            batchRepository.save(batch);
        } else if (request.movementType() == MovementType.STORAGE || request.movementType() == MovementType.TRANSFER) {
            batch.setStatus(BatchStatus.IN_STORAGE);
            batchRepository.save(batch);
        }
        auditService.record("BATCH_MOVEMENT_ADDED", "DrugBatch", id.toString(),
                request.movementType() + " of " + request.quantity() + " units at " + request.location());
        return get(id);
    }

    @Transactional
    public BatchDtos.BatchDetail addInspection(UUID id, BatchDtos.InspectionRequest request) {
        DrugBatch batch = requireBatch(id);
        QualityInspection inspection = new QualityInspection();
        inspection.setBatch(batch);
        inspection.setInspectionDate(request.inspectionDate());
        inspection.setInspectorName(request.inspectorName());
        inspection.setResult(request.result());
        inspection.setParameters(request.parameters());
        inspection.setFindings(request.findings());
        inspection.setCorrectiveAction(request.correctiveAction());
        inspectionRepository.save(inspection);
        if (request.result() == com.pharmaguard.api.domain.InspectionResult.FAIL
                && batch.getStatus() != BatchStatus.RECALLED) {
            batch.setStatus(BatchStatus.QUARANTINED);
            batchRepository.save(batch);
        }
        auditService.record("BATCH_INSPECTION_ADDED", "DrugBatch", id.toString(),
                "Inspection result " + request.result() + " for batch " + batch.getBatchNumber());
        return get(id);
    }

    @Transactional
    public BatchDtos.BatchDetail initiateRecall(UUID id, BatchDtos.RecallRequest request) {
        DrugBatch batch = requireBatch(id);
        if (batch.getStatus() == BatchStatus.RECALLED) {
            throw new BusinessRuleException("This batch already has an active recall");
        }
        RecallRecord recall = new RecallRecord();
        recall.setBatch(batch);
        recall.setRecallNumber(generateRecallNumber());
        recall.setReason(request.reason());
        recall.setClassification(request.classification());
        recall.setInitiatedAt(request.initiatedAt());
        recall.setQuantityAffected(request.quantityAffected());
        recall.setQuantityRecovered(0);
        recall.setRegulatoryBody(request.regulatoryBody());
        recall.setNotes(request.notes());
        recall.setStatus(RecallStatus.INITIATED);
        recallRepository.save(recall);
        batch.setStatus(BatchStatus.RECALLED);
        batchRepository.save(batch);
        auditService.record("BATCH_RECALL_INITIATED", "DrugBatch", id.toString(),
                "Recall " + recall.getRecallNumber() + " initiated for batch " + batch.getBatchNumber());
        return get(id);
    }

    @Transactional
    public BatchDtos.RecallView updateRecallStatus(UUID recallId, RecallStatus status, Integer quantityRecovered) {
        RecallRecord recall = recallRepository.findById(recallId)
                .orElseThrow(() -> new NotFoundException("Recall record not found"));
        if (recall.getStatus() == RecallStatus.COMPLETED || recall.getStatus() == RecallStatus.CANCELLED) {
            throw new BusinessRuleException("Completed or cancelled recalls cannot be changed");
        }
        recall.setStatus(status);
        if (status == RecallStatus.COMPLETED) {
            recall.setCompletedAt(LocalDate.now());
        }
        if (quantityRecovered != null) {
            if (quantityRecovered < 0 || quantityRecovered > recall.getQuantityAffected()) {
                throw new BusinessRuleException("Recovered quantity is outside the affected quantity range");
            }
            recall.setQuantityRecovered(quantityRecovered);
        }
        recallRepository.save(recall);
        auditService.record("RECALL_STATUS_CHANGED", "RecallRecord", recallId.toString(),
                "Recall " + recall.getRecallNumber() + " status set to " + status);
        return BatchDtos.RecallView.from(recall);
    }

    @Transactional(readOnly = true)
    public DrugBatch requireBatch(UUID id) {
        return batchRepository.findById(id).orElseThrow(() -> new NotFoundException("Batch not found"));
    }

    private List<BatchDtos.TraceEvent> buildTrace(
            DrugBatch batch,
            List<BatchMovement> movements,
            List<QualityInspection> inspections,
            List<RecallRecord> recalls
    ) {
        List<BatchDtos.TraceEvent> events = new ArrayList<>();
        events.add(new BatchDtos.TraceEvent(
                "BATCH_REGISTERED", "Batch registered",
                batch.getDrug().getName() + " / " + batch.getBatchNumber()
                        + " / " + batch.getQuantityManufactured() + " units",
                batch.getCreatedAt(), batch.getStatus().name()));
        for (BatchMovement movement : movements) {
            events.add(new BatchDtos.TraceEvent(
                    movement.getMovementType().name(), readableMovement(movement.getMovementType()),
                    movement.getLocation() + (movement.getCustodian() == null ? "" : " · " + movement.getCustodian())
                            + " · " + movement.getQuantity() + " units",
                    movement.getOccurredAt(), "RECORDED"));
        }
        for (QualityInspection inspection : inspections) {
            events.add(new BatchDtos.TraceEvent(
                    "QUALITY_INSPECTION", "Quality inspection: " + inspection.getResult(),
                    "Inspector " + inspection.getInspectorName(),
                    inspection.getInspectionDate().atStartOfDay().toInstant(ZoneOffset.UTC),
                    inspection.getResult().name()));
        }
        for (RecallRecord recall : recalls) {
            events.add(new BatchDtos.TraceEvent(
                    "RECALL", "Recall " + recall.getRecallNumber(),
                    recall.getReason() + " · " + recall.getClassification() + " · " + recall.getStatus(),
                    recall.getInitiatedAt().atStartOfDay().toInstant(ZoneOffset.UTC),
                    recall.getStatus().name()));
        }
        events.sort(Comparator.comparing(BatchDtos.TraceEvent::occurredAt));
        return events;
    }

    private String readableMovement(MovementType type) {
        return switch (type) {
            case MANUFACTURED -> "Manufactured";
            case STORAGE -> "Stored";
            case TRANSFER -> "Transferred";
            case DISTRIBUTION -> "Distributed";
            case RETURN -> "Returned";
            case DISPOSAL -> "Disposed";
        };
    }

    private String generateRecallNumber() {
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = "RC-" + LocalDate.now().getYear() + "-"
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(1, 100000));
            if (!recallRepository.existsByRecallNumber(candidate)) {
                return candidate;
            }
        }
        return "RC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
