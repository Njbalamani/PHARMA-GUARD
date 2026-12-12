package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.CaseReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CaseReviewRepository extends JpaRepository<CaseReview, UUID> {
    List<CaseReview> findBySafetyCaseIdOrderByCreatedAtDesc(UUID safetyCaseId);
}
