package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.AdverseEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface AdverseEventRepository extends JpaRepository<AdverseEvent, UUID> {
    List<AdverseEvent> findBySafetyCaseIdOrderByOnsetDateAsc(UUID safetyCaseId);

    long countBySafetyCaseId(UUID safetyCaseId);

    @Query("select a.eventTerm, count(a) from AdverseEvent a group by a.eventTerm order by count(a) desc")
    List<Object[]> topEventTerms(Pageable pageable);
}
