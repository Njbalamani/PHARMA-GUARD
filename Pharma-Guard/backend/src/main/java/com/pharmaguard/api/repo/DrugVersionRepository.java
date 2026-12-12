package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.DrugVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DrugVersionRepository extends JpaRepository<DrugVersion, UUID> {
    List<DrugVersion> findByDrugIdOrderByVersionNumberDesc(UUID drugId);
}
