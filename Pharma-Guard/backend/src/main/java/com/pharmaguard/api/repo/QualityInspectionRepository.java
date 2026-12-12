package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.InspectionResult;
import com.pharmaguard.api.domain.QualityInspection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface QualityInspectionRepository extends JpaRepository<QualityInspection, UUID> {
    List<QualityInspection> findByBatchIdOrderByInspectionDateDesc(UUID batchId);

    long countByResult(InspectionResult result);

    @Query("select q.result, count(q) from QualityInspection q group by q.result")
    List<Object[]> countGroupedByResult();
}
