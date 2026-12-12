package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.DrugStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface DrugRepository extends JpaRepository<Drug, UUID> {

    Optional<Drug> findByDrugCodeIgnoreCase(String drugCode);

    boolean existsByDrugCodeIgnoreCase(String drugCode);

    @Query("""
            select d from Drug d
            where (:q is null or lower(d.name) like lower(concat('%', :q, '%'))
                or lower(d.drugCode) like lower(concat('%', :q, '%'))
                or lower(coalesce(d.brandName, '')) like lower(concat('%', :q, '%'))
                or lower(coalesce(d.therapeuticCategory, '')) like lower(concat('%', :q, '%')))
              and (:status is null or d.status = :status)
            """)
    Page<Drug> search(@Param("q") String q, @Param("status") DrugStatus status, Pageable pageable);

    long countByStatus(DrugStatus status);
}
