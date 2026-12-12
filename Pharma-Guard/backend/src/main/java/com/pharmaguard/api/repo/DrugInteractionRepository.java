package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.DrugInteraction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DrugInteractionRepository extends JpaRepository<DrugInteraction, UUID> {

    @Query("""
            select i from DrugInteraction i
            where (i.drugA.id = :a and i.drugB.id = :b) or (i.drugA.id = :b and i.drugB.id = :a)
            """)
    List<DrugInteraction> findPair(@Param("a") UUID drugAId, @Param("b") UUID drugBId);

    @Query("""
            select i from DrugInteraction i
            where (:q is null or lower(i.drugA.name) like lower(concat('%', :q, '%'))
                or lower(i.drugB.name) like lower(concat('%', :q, '%')))
            """)
    Page<DrugInteraction> search(@Param("q") String q, Pageable pageable);

    long countByValidatedTrue();
}
