package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.RegulatoryReport;
import com.pharmaguard.api.domain.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface RegulatoryReportRepository extends JpaRepository<RegulatoryReport, UUID> {
    List<RegulatoryReport> findBySafetyCaseIdOrderByCreatedAtDesc(UUID safetyCaseId);

    boolean existsByReportNumber(String reportNumber);

    long countByStatus(ReportStatus status);

    @Query("""
            select r from RegulatoryReport r
            where (:q is null or lower(r.reportNumber) like lower(concat('%', :q, '%'))
                or lower(r.safetyCase.caseNumber) like lower(concat('%', :q, '%')))
              and (:status is null or r.status = :status)
            """)
    Page<RegulatoryReport> search(@Param("q") String q, @Param("status") ReportStatus status, Pageable pageable);
}
