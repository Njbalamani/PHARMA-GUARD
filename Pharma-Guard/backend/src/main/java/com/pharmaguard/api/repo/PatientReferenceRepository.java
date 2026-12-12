package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.PatientReference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PatientReferenceRepository extends JpaRepository<PatientReference, UUID> {
    Optional<PatientReference> findByPseudonymCode(String pseudonymCode);

    boolean existsByPseudonymCode(String pseudonymCode);
}
