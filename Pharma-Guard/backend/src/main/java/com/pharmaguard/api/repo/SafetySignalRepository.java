package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.SafetySignal;
import com.pharmaguard.api.domain.SignalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SafetySignalRepository extends JpaRepository<SafetySignal, UUID> {

    boolean existsBySignalCode(String signalCode);

    long countByStatus(SignalStatus status);

    long countByAiGeneratedTrue();

    boolean existsByDrugIdAndStatusIn(UUID drugId, List<SignalStatus> statuses);

    List<SafetySignal> findAllByOrderByDetectedAtDesc();

    @Query("""
            select s from SafetySignal s
            where (:q is null or lower(s.title) like lower(concat('%', :q, '%'))
                or lower(coalesce(s.drug.name, '')) like lower(concat('%', :q, '%')))
              and (:status is null or s.status = :status)
            """)
    Page<SafetySignal> search(@Param("q") String q, @Param("status") SignalStatus status, Pageable pageable);
}
