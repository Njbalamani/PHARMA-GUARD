package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.BatchStatus;
import com.pharmaguard.api.domain.DrugBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DrugBatchRepository extends JpaRepository<DrugBatch, UUID> {

    List<DrugBatch> findByDrugIdOrderByExpiryDateAsc(UUID drugId);

    boolean existsByDrugIdAndBatchNumberIgnoreCase(UUID drugId, String batchNumber);

    long countByStatus(BatchStatus status);

    long countByExpiryDateBefore(LocalDate date);

    @Query("""
            select b from DrugBatch b join b.drug d
            where (:q is null or lower(b.batchNumber) like lower(concat('%', :q, '%'))
                or lower(d.name) like lower(concat('%', :q, '%')))
              and (:status is null or b.status = :status)
            """)
    Page<DrugBatch> search(@Param("q") String q, @Param("status") BatchStatus status, Pageable pageable);
}
