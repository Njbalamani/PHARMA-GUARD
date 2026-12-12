package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.RecallRecord;
import com.pharmaguard.api.domain.RecallStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RecallRecordRepository extends JpaRepository<RecallRecord, UUID> {
    List<RecallRecord> findByBatchIdOrderByInitiatedAtDesc(UUID batchId);

    boolean existsByRecallNumber(String recallNumber);

    long countByStatus(RecallStatus status);
}
