package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.BatchMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BatchMovementRepository extends JpaRepository<BatchMovement, UUID> {
    List<BatchMovement> findByBatchIdOrderByOccurredAtAsc(UUID batchId);
}
