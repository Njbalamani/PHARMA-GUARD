package com.pharmaguard.api.service;

import com.pharmaguard.api.client.AiClient;
import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.common.SafetyNotes;
import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.SafetySignal;
import com.pharmaguard.api.domain.SignalStatus;
import com.pharmaguard.api.dto.AiDtos;
import com.pharmaguard.api.dto.SignalDtos;
import com.pharmaguard.api.repo.SafetySignalRepository;
import com.pharmaguard.api.repo.DrugRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class SignalService {

    private final SafetySignalRepository signalRepository;
    private final DrugRepository drugRepository;
    private final AiClient aiClient;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<SignalDtos.SignalView> search(String q, SignalStatus status, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return signalRepository.search(query, status, pageable).map(SignalDtos.SignalView::from);
    }

    @Transactional(readOnly = true)
    public List<SignalDtos.SignalView> list() {
        return signalRepository.findAllByOrderByDetectedAtDesc().stream()
                .map(SignalDtos.SignalView::from)
                .toList();
    }

    @Transactional
    public SignalDtos.SignalView update(UUID id, SignalDtos.UpdateSignalRequest request, String actor) {
        SafetySignal signal = signalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Safety signal not found"));
        signal.setStatus(request.status());
        if (request.notes() != null) {
            signal.setNotes(request.notes());
        }
        signal.setReviewedBy(actor);
        signalRepository.save(signal);
        auditService.record("SIGNAL_STATUS_CHANGED", "SafetySignal", id.toString(),
                "Signal " + signal.getSignalCode() + " status set to " + request.status());
        return SignalDtos.SignalView.from(signal);
    }

    @Transactional
    public Map<String, Object> analyze(AiDtos.GenerateSignalRequest request, String actor) {
        UUID drugId;
        try {
            drugId = UUID.fromString(request.drugId());
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleException("drugId must be a valid UUID");
        }
        Drug drug = drugRepository.findById(drugId)
                .orElseThrow(() -> new NotFoundException("Drug not found"));

        Map<String, Object> payload = new HashMap<>();
        payload.put("drug_name", drug.getName());
        payload.put("drug_total_cases", request.drugTotalCases());
        payload.put("events", toCountMaps(request.events()));
        payload.put("background_events", toCountMaps(request.backgroundEvents()));
        payload.put("total_background_cases", request.totalBackgroundCases());
        payload.put("min_cases", request.minCases() == null ? 3 : request.minCases());

        Map<String, Object> result = aiClient.detectSignals(payload);
        List<SignalDtos.SignalView> created = new ArrayList<>();
        if (request.persist()) {
            Object signalsObj = result.get("signals");
            if (signalsObj instanceof List<?> signals) {
                for (Object item : signals) {
                    if (!(item instanceof Map<?, ?> signal)) {
                        continue;
                    }
                    if (!Boolean.TRUE.equals(signal.get("statistical_signal"))) {
                        continue;
                    }
                    SafetySignal entity = mapSignal(drug, signal, result);
                    signalRepository.save(entity);
                    created.add(SignalDtos.SignalView.from(entity));
                    auditService.record("SIGNAL_CREATED_FROM_AI", "SafetySignal", entity.getId().toString(),
                            "AI-assisted signal candidate " + entity.getSignalCode() + " for " + drug.getDrugCode()
                                    + " term=" + entity.getTitle());
                }
            }
        }
        Map<String, Object> response = new HashMap<>(result);
        response.put("created_signals", created);
        response.put("note", SafetyNotes.SIGNAL_NOTE + " " + SafetyNotes.AI_DISCLAIMER);
        return response;
    }

    private List<Map<String, Object>> toCountMaps(List<AiDtos.EventCount> events) {
        if (events == null) {
            return List.of();
        }
        return events.stream()
                .map(event -> Map.<String, Object>of("term", event.term(), "count", event.count()))
                .toList();
    }

    private SafetySignal mapSignal(Drug drug, Map<?, ?> signal, Map<String, Object> aiResult) {
        SafetySignal entity = new SafetySignal();
        entity.setSignalCode(generateSignalCode());
        entity.setDrug(drug);
        Object term = signal.get("term");
        entity.setTitle(drug.getName() + " · " + term);
        entity.setDescription("AI-assisted disproportionality candidate generated from supplied aggregate counts.");
        entity.setSource("AI_ASSISTED_DISPROPORTIONALITY");
        entity.setStatus(SignalStatus.NEW);
        entity.setCaseCount(signal.get("case_count") instanceof Number number ? number.intValue() : 0);
        entity.setPrr(signal.get("prr") instanceof Number number ? number.doubleValue() : null);
        entity.setChiSquare(signal.get("chi_square") instanceof Number number ? number.doubleValue() : null);
        entity.setDetectedAt(Instant.now());
        entity.setAiGenerated(true);
        entity.setAiModelVersion(aiResult.get("model_version") == null ? null : String.valueOf(aiResult.get("model_version")));
        String explanation = "Thresholds: PRR >= 2.0, chi-square >= 4.0, minimum cases met. ";
        if (signal.get("explanation") instanceof List<?> reasons) {
            explanation += String.join("; ", reasons.stream().map(String::valueOf).toList());
        }
        entity.setExplanation(explanation);
        entity.setNotes("AI-assisted candidate. Human review required before any signal classification.");
        return entity;
    }

    private String generateSignalCode() {
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = "SIG-" + LocalDate.now().getYear() + "-"
                    + String.format("%04d", ThreadLocalRandom.current().nextInt(1, 10000));
            if (!signalRepository.existsBySignalCode(candidate)) {
                return candidate;
            }
        }
        return "SIG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
