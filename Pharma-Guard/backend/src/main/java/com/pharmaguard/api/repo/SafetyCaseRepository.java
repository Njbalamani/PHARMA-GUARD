package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.CaseStatus;
import com.pharmaguard.api.domain.SafetyCase;
import com.pharmaguard.api.domain.Severity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SafetyCaseRepository extends JpaRepository<SafetyCase, UUID> {

    Optional<SafetyCase> findByCaseNumber(String caseNumber);

    boolean existsByCaseNumber(String caseNumber);

    long countByStatus(CaseStatus status);

    @Query("""
            select c from SafetyCase c
            where (:q is null or lower(c.caseNumber) like lower(concat('%', :q, '%'))
                or lower(c.drug.name) like lower(concat('%', :q, '%')))
              and (:status is null or c.status = :status)
              and (:drugId is null or c.drug.id = :drugId)
            """)
    Page<SafetyCase> search(@Param("q") String q, @Param("status") CaseStatus status,
                            @Param("drugId") UUID drugId, Pageable pageable);

    @Query("select c.severity, count(c) from SafetyCase c group by c.severity")
    List<Object[]> countBySeverity();

    @Query("select c.status, count(c) from SafetyCase c group by c.status")
    List<Object[]> countGroupedByStatus();

    @Query("""
            select c.drug.id, c.drug.name, count(c)
            from SafetyCase c group by c.drug.id, c.drug.name order by count(c) desc
            """)
    List<Object[]> topDrugsByCaseCount(Pageable pageable);

    @Query("""
            select coalesce(m.name, 'Unassigned'), count(c)
            from SafetyCase c join c.drug d left join d.manufacturer m
            group by m.name order by count(c) desc
            """)
    List<Object[]> casesByManufacturer();

    @Query("select c.receivedDate, c.severity, c.seriousness, c.createdAt, c.closedDate from SafetyCase c")
    List<Object[]> caseTimelineProjection();

    @Query("select c.outcome, count(c) from SafetyCase c group by c.outcome")
    List<Object[]> countByOutcome();

    long countBySeverity(Severity severity);

    long countBySeriousness(com.pharmaguard.api.domain.Seriousness seriousness);

    @Query("select c from SafetyCase c where c.receivedDate >= :from and c.receivedDate <= :to")
    List<SafetyCase> findBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select c from SafetyCase c order by c.createdAt desc")
    List<SafetyCase> findRecent(Pageable pageable);
}
