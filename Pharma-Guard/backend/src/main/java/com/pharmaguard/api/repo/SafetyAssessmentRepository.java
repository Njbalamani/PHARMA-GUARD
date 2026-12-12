package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.SafetyAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SafetyAssessmentRepository extends JpaRepository<SafetyAssessment, UUID> {
    List<SafetyAssessment> findBySafetyCaseIdOrderByAssessedAtDesc(UUID safetyCaseId);
}
