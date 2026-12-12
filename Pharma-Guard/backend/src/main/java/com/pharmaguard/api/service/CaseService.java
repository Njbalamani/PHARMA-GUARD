package com.pharmaguard.api.service;

import com.pharmaguard.api.client.AiClient;
import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.common.SafetyNotes;
import com.pharmaguard.api.domain.AdverseEvent;
import com.pharmaguard.api.domain.AgeGroup;
import com.pharmaguard.api.domain.CaseOutcome;
import com.pharmaguard.api.domain.CaseReview;
import com.pharmaguard.api.domain.CaseStatus;
import com.pharmaguard.api.domain.Causality;
import com.pharmaguard.api.domain.PatientReference;
import com.pharmaguard.api.domain.Reporter;
import com.pharmaguard.api.domain.ReviewDecision;
import com.pharmaguard.api.domain.SafetyAssessment;
import com.pharmaguard.api.domain.SafetyCase;
import com.pharmaguard.api.domain.Seriousness;
import com.pharmaguard.api.domain.Severity;
import com.pharmaguard.api.domain.Sex;
import com.pharmaguard.api.domain.SignalStatus;
import com.pharmaguard.api.dto.CaseDtos;
import com.pharmaguard.api.repo.AdverseEventRepository;
import com.pharmaguard.api.repo.CaseReviewRepository;
import com.pharmaguard.api.repo.PatientReferenceRepository;
import com.pharmaguard.api.repo.ReporterRepository;
import com.pharmaguard.api.repo.SafetyAssessmentRepository;
import com.pharmaguard.api.repo.SafetyCaseRepository;
import com.pharmaguard.api.repo.SafetySignalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class CaseService {

    private final SafetyCaseRepository caseRepository;
    private final SafetyAssessmentRepository assessmentRepository;
    private final CaseReviewRepository reviewRepository;
    private final AdverseEventRepository eventRepository;
    private final PatientReferenceRepository patientRepository;
    private final ReporterRepository reporterRepository;
    private final SafetySignalRepository signalRepository;
    private final DrugService drugService;
    private final AiClient aiClient;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<CaseDtos.CaseSummary> search(String q, CaseStatus status, UUID drugId, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return caseRepository.search(query, status, drugId, pageable)
                .map(CaseDtos.CaseSummary::from);
    }

    @Transactional(readOnly = true)
    public CaseDtos.CaseDetail get(UUID id) {
        SafetyCase safetyCase = requireCase(id);
        return CaseDtos.CaseDetail.from(
                safetyCase,
                assessmentRepository.findBySafetyCaseIdOrderByAssessedAtDesc(id),
                reviewRepository.findBySafetyCaseIdOrderByCreatedAtDesc(id)
        );
    }

    @Transactional
    public CaseDtos.CaseDetail create(CaseDtos.CreateCaseRequest request, String actor) {
        SafetyCase safetyCase = new SafetyCase();
        safetyCase.setCaseNumber(generateCaseNumber());
        safetyCase.setDrug(drugService.requireDrug(request.drugId()));
        safetyCase.setReceivedDate(request.receivedDate());
        safetyCase.setInitialReportDate(request.receivedDate());
        safetyCase.setNarrative(request.narrative());
        safetyCase.setSeriousness(request.seriousness());
        safetyCase.setSeverity(request.severity());
        safetyCase.setOutcome(request.outcome());
        safetyCase.setCaseType(request.caseType());
        safetyCase.setAssignedTo(request.assignedTo());
        safetyCase.setStatus(CaseStatus.DRAFT);

        if (request.patient() != null) {
            CaseDtos.PatientInput input = request.patient();
            PatientReference patient = new PatientReference();
            patient.setPseudonymCode(generatePseudonym());
            patient.setAgeGroup(input.ageGroup() == null ? AgeGroup.UNKNOWN : input.ageGroup());
            patient.setSex(input.sex() == null ? Sex.UNKNOWN : input.sex());
            patient.setWeightKg(input.weightKg());
            patient.setCountry(input.country());
            patient.setMedicalHistory(input.medicalHistory());
            patient.setConcomitantMedications(input.concomitantMedications());
            patient.setNotes(input.notes());
            safetyCase.setPatient(patientRepository.save(patient));
        }
        if (request.reporter() != null) {
            CaseDtos.ReporterInput input = request.reporter();
            Reporter reporter = new Reporter();
            reporter.setName(input.name() == null || input.name().isBlank() ? "Anonymous reporter" : input.name().trim());
            reporter.setReporterType(input.reporterType() == null
                    ? com.pharmaguard.api.domain.ReporterType.OTHER : input.reporterType());
            reporter.setOrganization(input.organization());
            reporter.setEmail(input.email());
            reporter.setPhone(input.phone());
            reporter.setCountry(input.country());
            reporter.setConsentToContact(input.consentToContact());
            safetyCase.setReporter(reporterRepository.save(reporter));
        }
        SafetyCase saved = caseRepository.save(safetyCase);
        auditService.record("CASE_CREATED", "SafetyCase", saved.getId().toString(),
                "Created case " + saved.getCaseNumber() + " for drug " + saved.getDrug().getDrugCode());
        return get(saved.getId());
    }

    @Transactional
    public CaseDtos.CaseDetail addEvent(UUID caseId, CaseDtos.AddEventRequest request) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getStatus() == CaseStatus.CLOSED) {
            throw new BusinessRuleException("Closed cases must be reopened with a follow-up before adding events");
        }
        AdverseEvent event = new AdverseEvent();
        event.setEventTerm(request.eventTerm());
        event.setMeddraCode(request.meddraCode());
        event.setDescription(request.description());
        event.setSeverity(request.severity());
        event.setSeriousness(request.seriousness());
        event.setOnsetDate(request.onsetDate());
        event.setResolutionDate(request.resolutionDate());
        event.setOutcome(request.outcome());
        event.setCausality(request.causality());
        event.setActionTaken(request.actionTaken());
        safetyCase.addAdverseEvent(event);
        if (severityRank(request.severity()) > severityRank(safetyCase.getSeverity())) {
            safetyCase.setSeverity(request.severity());
        }
        if (request.seriousness() == Seriousness.SERIOUS) {
            safetyCase.setSeriousness(Seriousness.SERIOUS);
        }
        if (request.outcome() == CaseOutcome.FATAL) {
            safetyCase.setOutcome(CaseOutcome.FATAL);
        }
        caseRepository.save(safetyCase);
        auditService.record("CASE_EVENT_ADDED", "SafetyCase", caseId.toString(),
                "Added adverse event '" + request.eventTerm() + "' to case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional
    public CaseDtos.CaseDetail addAssessment(UUID caseId, CaseDtos.AssessmentRequest request, String actor) {
        SafetyCase safetyCase = requireCase(caseId);
        SafetyAssessment assessment = new SafetyAssessment();
        assessment.setSafetyCase(safetyCase);
        assessment.setAssessmentType(request.assessmentType());
        assessment.setConclusion(request.conclusion());
        assessment.setRationale(request.rationale());
        assessment.setAssessedBy(actor);
        assessmentRepository.save(assessment);
        auditService.record("CASE_ASSESSMENT_ADDED", "SafetyCase", caseId.toString(),
                "Added " + request.assessmentType() + " assessment to case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional
    public CaseDtos.CaseDetail submit(UUID caseId, String actor) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getStatus() != CaseStatus.DRAFT && safetyCase.getStatus() != CaseStatus.NEEDS_INFO) {
            throw new BusinessRuleException("Only draft or needs-information cases can be submitted");
        }
        if (safetyCase.getAdverseEvents().isEmpty()) {
            throw new BusinessRuleException("At least one adverse event is required before submission");
        }
        safetyCase.setStatus(CaseStatus.SUBMITTED);
        caseRepository.save(safetyCase);
        recordReview(safetyCase, actor, ReviewDecision.PENDING, "SUBMISSION", "Case submitted for pharmacovigilance review");
        auditService.record("CASE_SUBMITTED", "SafetyCase", caseId.toString(),
                "Submitted case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional
    public CaseDtos.CaseDetail startReview(UUID caseId, String actor) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getStatus() != CaseStatus.SUBMITTED) {
            throw new BusinessRuleException("Only submitted cases can move to under-review");
        }
        safetyCase.setStatus(CaseStatus.UNDER_REVIEW);
        caseRepository.save(safetyCase);
        recordReview(safetyCase, actor, ReviewDecision.PENDING, "TRIAGE", "Case triage started");
        auditService.record("CASE_REVIEW_STARTED", "SafetyCase", caseId.toString(),
                "Started review for case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional
    public CaseDtos.CaseDetail review(UUID caseId, CaseDtos.TransitionRequest request, String actor) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getStatus() != CaseStatus.SUBMITTED && safetyCase.getStatus() != CaseStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("Review decisions are only allowed for submitted or under-review cases");
        }
        if (request.decision() == ReviewDecision.PENDING) {
            throw new BusinessRuleException("A review decision must be APPROVED, REJECTED or NEEDS_INFO");
        }
        CaseStatus newStatus = switch (request.decision()) {
            case APPROVED -> CaseStatus.APPROVED;
            case REJECTED -> CaseStatus.REJECTED;
            case NEEDS_INFO -> CaseStatus.NEEDS_INFO;
            default -> throw new BusinessRuleException("Unsupported review decision");
        };
        safetyCase.setStatus(newStatus);
        if (newStatus == CaseStatus.APPROVED) {
            safetyCase.setClosedDate(null);
        }
        caseRepository.save(safetyCase);
        recordReview(safetyCase, actor, request.decision(),
                request.reviewStage() == null || request.reviewStage().isBlank() ? "CLINICAL_REVIEW" : request.reviewStage(),
                request.comments());
        auditService.record("CASE_REVIEWED", "SafetyCase", caseId.toString(),
                "Decision " + request.decision() + " for case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional
    public CaseDtos.CaseDetail close(UUID caseId, String actor) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getStatus() != CaseStatus.APPROVED) {
            throw new BusinessRuleException("Only approved cases can be closed");
        }
        safetyCase.setStatus(CaseStatus.CLOSED);
        safetyCase.setClosedDate(LocalDate.now());
        caseRepository.save(safetyCase);
        recordReview(safetyCase, actor, ReviewDecision.APPROVED, "CLOSURE", "Case closed");
        auditService.record("CASE_CLOSED", "SafetyCase", caseId.toString(),
                "Closed case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional
    public CaseDtos.CaseDetail followUp(UUID caseId, CaseDtos.FollowUpRequest request, String actor) {
        SafetyCase safetyCase = requireCase(caseId);
        safetyCase.setFollowUpCount(safetyCase.getFollowUpCount() + 1);
        if (request.assignedTo() != null && !request.assignedTo().isBlank()) {
            safetyCase.setAssignedTo(request.assignedTo());
        }
        if (safetyCase.getStatus() == CaseStatus.CLOSED || safetyCase.getStatus() == CaseStatus.REJECTED
                || safetyCase.getStatus() == CaseStatus.APPROVED) {
            safetyCase.setStatus(CaseStatus.UNDER_REVIEW);
            safetyCase.setClosedDate(null);
        }
        caseRepository.save(safetyCase);
        recordReview(safetyCase, actor, ReviewDecision.PENDING, "FOLLOW_UP", request.comments());
        auditService.record("CASE_FOLLOW_UP", "SafetyCase", caseId.toString(),
                "Follow-up #" + safetyCase.getFollowUpCount() + " for case " + safetyCase.getCaseNumber());
        return get(caseId);
    }

    @Transactional(readOnly = true)
    public CaseDtos.PatientSensitiveView patient(UUID caseId) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getPatient() == null) {
            throw new NotFoundException("Case has no patient reference");
        }
        return CaseDtos.PatientSensitiveView.from(safetyCase.getPatient());
    }

    @Transactional(readOnly = true)
    public CaseDtos.ReporterSensitiveView reporter(UUID caseId) {
        SafetyCase safetyCase = requireCase(caseId);
        if (safetyCase.getReporter() == null) {
            throw new NotFoundException("Case has no reporter reference");
        }
        return CaseDtos.ReporterSensitiveView.from(safetyCase.getReporter());
    }

    @Transactional
    public Map<String, Object> classifyWithAi(UUID caseId) {
        SafetyCase safetyCase = requireCase(caseId);
        Map<String, Object> result = aiClient.classify(safetyCase.getNarrative());
        Object category = result.get("predicted_category");
        Object confidence = result.get("confidence");
        if (category != null) {
            safetyCase.setAiClassifiedCategory(String.valueOf(category));
        }
        if (result.get("model_version") != null) {
            safetyCase.setAiModelVersion(String.valueOf(result.get("model_version")));
        }
        caseRepository.save(safetyCase);
        auditService.record("CASE_AI_CLASSIFIED", "SafetyCase", caseId.toString(),
                "AI classification category=" + category + " confidence=" + confidence
                        + " model=" + result.get("model_version"));
        return result;
    }

    @Transactional
    public Map<String, Object> summarizeWithAi(UUID caseId) {
        SafetyCase safetyCase = requireCase(caseId);
        Map<String, Object> result = aiClient.summarize(safetyCase.getNarrative(), 3);
        Object summary = result.get("summary");
        if (summary != null) {
            safetyCase.setAiSummary(String.valueOf(summary));
        }
        if (result.get("model_version") != null) {
            safetyCase.setAiModelVersion(String.valueOf(result.get("model_version")));
        }
        caseRepository.save(safetyCase);
        auditService.record("CASE_AI_SUMMARIZED", "SafetyCase", caseId.toString(),
                "AI summary generated model=" + result.get("model_version"));
        Map<String, Object> response = new HashMap<>(result);
        response.put("saved_summary", summary);
        return response;
    }

    @Transactional
    public Map<String, Object> prioritizeWithAi(UUID caseId) {
        SafetyCase safetyCase = requireCase(caseId);
        Map<String, Object> payload = new HashMap<>();
        payload.put("seriousness", safetyCase.getSeriousness().name());
        payload.put("severity", safetyCase.getSeverity().name());
        payload.put("outcome", safetyCase.getOutcome().name());
        payload.put("age_group", safetyCase.getPatient() == null ? null
                : safetyCase.getPatient().getAgeGroup().name().toLowerCase());
        payload.put("hospitalization", false);
        payload.put("has_signal", signalRepository.existsByDrugIdAndStatusIn(
                safetyCase.getDrug().getId(), List.of(SignalStatus.NEW, SignalStatus.UNDER_REVIEW, SignalStatus.CONFIRMED)));
        payload.put("follow_up_count", safetyCase.getFollowUpCount());
        payload.put("narrative", safetyCase.getNarrative());
        Map<String, Object> result = aiClient.prioritize(payload);
        Object score = result.get("priority_score");
        if (score instanceof Number number) {
            safetyCase.setPriorityScore(number.doubleValue());
            caseRepository.save(safetyCase);
        }
        auditService.record("CASE_AI_PRIORITIZED", "SafetyCase", caseId.toString(),
                "AI priority score=" + score + " tier=" + result.get("priority_tier"));
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> duplicateCheck(UUID caseId) {
        SafetyCase target = requireCase(caseId);
        List<SafetyCase> recent = caseRepository.findRecent(PageRequest.of(0, 50));
        List<Map<String, Object>> payload = new ArrayList<>();
        for (SafetyCase item : recent) {
            if (item.getNarrative() == null || item.getNarrative().isBlank()) {
                continue;
            }
            Map<String, Object> entry = new HashMap<>();
            entry.put("id", item.getCaseNumber());
            entry.put("narrative", item.getNarrative());
            if (item.getPatient() != null) {
                entry.put("age_group", item.getPatient().getAgeGroup().name().toLowerCase());
                entry.put("sex", item.getPatient().getSex().name().toLowerCase());
            }
            entry.put("drug_name", item.getDrug().getName());
            if (!item.getAdverseEvents().isEmpty()) {
                entry.put("reaction_term", item.getAdverseEvents().get(0).getEventTerm());
            }
            payload.add(entry);
        }
        Map<String, Object> result = aiClient.detectDuplicates(payload, 0.6);
        auditService.record("CASE_AI_DUPLICATE_SCREEN", "SafetyCase", caseId.toString(),
                "Duplicate screening against " + payload.size() + " recent cases; target=" + target.getCaseNumber());
        return result;
    }

    @Transactional(readOnly = true)
    public SafetyCase requireCase(UUID id) {
        return caseRepository.findById(id).orElseThrow(() -> new NotFoundException("Safety case not found"));
    }

    private void recordReview(SafetyCase safetyCase, String actor, ReviewDecision decision, String stage, String comments) {
        CaseReview review = new CaseReview();
        review.setSafetyCase(safetyCase);
        review.setReviewer(actor);
        review.setDecision(decision);
        review.setReviewStage(stage);
        review.setComments(comments);
        reviewRepository.save(review);
    }

    private String generateCaseNumber() {
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = "PG-" + LocalDate.now().getYear() + "-"
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(1, 100000));
            if (!caseRepository.existsByCaseNumber(candidate)) {
                return candidate;
            }
        }
        return "PG-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String generatePseudonym() {
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = "PT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (!patientRepository.existsByPseudonymCode(candidate)) {
                return candidate;
            }
        }
        return "PT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private int severityRank(Severity severity) {
        return switch (severity) {
            case UNKNOWN -> 0;
            case MILD -> 1;
            case MODERATE -> 2;
            case SEVERE -> 3;
            case LIFE_THREATENING -> 4;
        };
    }
}
