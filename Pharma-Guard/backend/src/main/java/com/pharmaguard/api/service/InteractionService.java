package com.pharmaguard.api.service;

import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.common.SafetyNotes;
import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.DrugInteraction;
import com.pharmaguard.api.domain.InteractionSeverity;
import com.pharmaguard.api.dto.InteractionDtos;
import com.pharmaguard.api.repo.DrugInteractionRepository;
import com.pharmaguard.api.repo.DrugRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InteractionService {

    private final DrugInteractionRepository interactionRepository;
    private final DrugRepository drugRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public InteractionDtos.CheckResponse check(UUID drugAId, UUID drugBId) {
        Drug drugA = drugRepository.findById(drugAId)
                .orElseThrow(() -> new NotFoundException("First drug not found"));
        Drug drugB = drugRepository.findById(drugBId)
                .orElseThrow(() -> new NotFoundException("Second drug not found"));
        List<String> warnings = new ArrayList<>();
        if (drugA.getId().equals(drugB.getId())) {
            warnings.add("The same drug was selected twice; no interaction screen was performed.");
            return new InteractionDtos.CheckResponse(false, List.of(), warnings, SafetyNotes.INTERACTION_DISCLAIMER);
        }
        List<DrugInteraction> interactions = interactionRepository.findPair(drugAId, drugBId);
        if (interactions.isEmpty()) {
            warnings.add("No interaction reference record was found for this pair. Absence of a record does not confirm safety.");
        } else {
            if (interactions.stream().anyMatch(item -> !item.isValidated())) {
                warnings.add("One or more matching reference records are not validated; treat them as incomplete.");
            }
            if (interactions.stream().anyMatch(item -> item.getSeverity() == InteractionSeverity.UNKNOWN)) {
                warnings.add("Severity metadata is incomplete for at least one matching record.");
            }
            if (interactions.stream().anyMatch(item -> item.getEvidenceSummary() == null || item.getEvidenceSummary().isBlank())) {
                warnings.add("Supporting evidence summary is missing for at least one record.");
            }
        }
        return new InteractionDtos.CheckResponse(
                !interactions.isEmpty(),
                interactions.stream().map(InteractionDtos.InteractionView::from).toList(),
                warnings,
                SafetyNotes.INTERACTION_DISCLAIMER
        );
    }

    @Transactional(readOnly = true)
    public Page<InteractionDtos.InteractionView> search(String q, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return interactionRepository.search(query, pageable).map(InteractionDtos.InteractionView::from);
    }

    @Transactional
    public InteractionDtos.InteractionView create(InteractionDtos.CreateInteractionRequest request, String actor) {
        if (request.drugAId().equals(request.drugBId())) {
            throw new BusinessRuleException("A drug cannot be paired with itself");
        }
        Drug drugA = drugRepository.findById(request.drugAId())
                .orElseThrow(() -> new NotFoundException("First drug not found"));
        Drug drugB = drugRepository.findById(request.drugBId())
                .orElseThrow(() -> new NotFoundException("Second drug not found"));
        if (!interactionRepository.findPair(drugA.getId(), drugB.getId()).isEmpty()) {
            throw new BusinessRuleException("An interaction reference already exists for this pair");
        }
        if (request.sourceDataset() == null || request.sourceDataset().isBlank()) {
            throw new BusinessRuleException("A source dataset is mandatory for interaction reference data");
        }
        DrugInteraction interaction = new DrugInteraction();
        interaction.setDrugA(drugA);
        interaction.setDrugB(drugB);
        interaction.setSeverity(request.severity());
        interaction.setMechanism(request.mechanism());
        interaction.setEvidenceSummary(request.evidenceSummary());
        interaction.setSourceDataset(request.sourceDataset().trim());
        interaction.setSourceReference(request.sourceReference());
        interaction.setValidated(request.validated());
        if (request.validated()) {
            interaction.setReviewedBy(actor);
            interaction.setReviewedAt(Instant.now());
        }
        DrugInteraction saved = interactionRepository.save(interaction);
        auditService.record("INTERACTION_CREATED", "DrugInteraction", saved.getId().toString(),
                "Recorded interaction reference for " + drugA.getName() + " / " + drugB.getName()
                        + " source=" + saved.getSourceDataset());
        return InteractionDtos.InteractionView.from(saved);
    }
}
