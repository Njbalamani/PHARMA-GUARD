package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.ActiveIngredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActiveIngredientRepository extends JpaRepository<ActiveIngredient, UUID> {
    List<ActiveIngredient> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
