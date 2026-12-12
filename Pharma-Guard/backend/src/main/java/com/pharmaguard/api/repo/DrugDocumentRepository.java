package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.DrugDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DrugDocumentRepository extends JpaRepository<DrugDocument, UUID> {
    List<DrugDocument> findByDrugIdOrderByCreatedAtDesc(UUID drugId);
}
