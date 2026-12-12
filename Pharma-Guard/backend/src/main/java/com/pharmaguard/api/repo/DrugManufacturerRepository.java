package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.DrugManufacturer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DrugManufacturerRepository extends JpaRepository<DrugManufacturer, UUID> {
    List<DrugManufacturer> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
