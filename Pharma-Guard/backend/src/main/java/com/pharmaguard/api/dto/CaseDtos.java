package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.AdverseEvent;
import com.pharmaguard.api.domain.AgeGroup;
import com.pharmaguard.api.domain.CaseOutcome;
import com.pharmaguard.api.domain.CaseReview;
import com.pharmaguard.api.domain.CaseStatus;
import com.pharmaguard.api.domain.Causality;
import com.pharmaguard.api.domain.PatientReference;
import com.pharmaguard.api.domain.Reporter;
import com.pharmaguard.api.domain.ReporterType;
import com.pharmaguard.api.domain.ReviewDecision;
import com.pharmaguard.api.domain.SafetyAssessment;
import com.pharmaguard.api.domain.SafetyCase;
import com.pharmaguard.api.domain.Seriousness;
import com.pharmaguard.api.domain.Severity;
import com.pharmaguard.api.domain.Sex;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CaseDtos {

    private CaseDtos() {
    }

    public record CaseSummary(
            UUID id,
            String caseNumber,
            UUID drugId,
            String drugName,
            String status,
            String seriousness,
            String severity,
            String outcome,
            LocalDate receivedDate,
            int followUpCount,
            Double priorityScore,
            String assignedTo,
            String aiClassifiedCategory,
            Instant createdAt
    ) {
        public static CaseSummary from(SafetyCase safetyCase) {
            return new CaseSummary(
                    safetyCase.getId(), safetyCase.getCaseNumber(), safetyCase.getDrug().getId(),
                    safetyCase.getDrug().getName(), safetyCase.getStatus().name(),
                    safetyCase.getSeriousness().name(), safetyCase.getSeverity().name(),
                    safetyCase.getOutcome().name(), safetyCase.getReceivedDate(), safetyCase.getFollowUpCount(),
                    safetyCase.getPriorityScore(), safetyCase.getAssignedTo(),
                    safetyCase.getAiClassifiedCategory(), safetyCase.getCreatedAt()
            );
        }
    }

    public record PatientView(
            String pseudonym,
            String ageGroup,
            String sex,
            Double weightKg,
            String country
    ) {
        public static PatientView from(PatientReference patient) {
            if (patient == null) {
                return null;
            }
            return new PatientView(
                    patient.getPseudonymCode(), patient.getAgeGroup().name(), patient.getSex().name(),
                    patient.getWeightKg(), patient.getCountry()
            );
        }
    }

    public record PatientSensitiveView(
            UUID id,
            String pseudonym,
            String ageGroup,
            String sex,
            Double weightKg,
            String country,
            String medicalHistory,
            String concomitantMedications,
            String notes
    ) {
        public static PatientSensitiveView from(PatientReference patient) {
            return new PatientSensitiveView(
                    patient.getId(), patient.getPseudonymCode(), patient.getAgeGroup().name(),
                    patient.getSex().name(), patient.getWeightKg(), patient.getCountry(),
                    patient.getMedicalHistory(), patient.getConcomitantMedications(), patient.getNotes()
            );
        }
    }

    public record ReporterView(
            UUID id,
            String name,
            String reporterType,
            String organization,
            String country,
            boolean consentToContact
    ) {
        public static ReporterView from(Reporter reporter) {
            if (reporter == null) {
                return null;
            }
            return new ReporterView(
                    reporter.getId(), reporter.getName(), reporter.getReporterType().name(),
                    reporter.getOrganization(), reporter.getCountry(), reporter.isConsentToContact()
            );
        }
    }

    public record ReporterSensitiveView(
            UUID id,
            String name,
            String reporterType,
            String organization,
            String email,
            String phone,
            String country,
            boolean consentToContact
    ) {
        public static ReporterSensitiveView from(Reporter reporter) {
            return new ReporterSensitiveView(
                    reporter.getId(), reporter.getName(), reporter.getReporterType().name(),
                    reporter.getOrganization(), reporter.getEmail(), reporter.getPhone(),
                    reporter.getCountry(), reporter.isConsentToContact()
            );
        }
    }

    public record EventView(
            UUID id,
            String eventTerm,
            String meddraCode,
            String description,
            String severity,
            String seriousness,
            LocalDate onsetDate,
            LocalDate resolutionDate,
            String outcome,
            String causality,
            String actionTaken
    ) {
        public static EventView from(AdverseEvent event) {
            return new EventView(
                    event.getId(), event.getEventTerm(), event.getMeddraCode(), event.getDescription(),
                    event.getSeverity().name(), event.getSeriousness().name(), event.getOnsetDate(),
                    event.getResolutionDate(), event.getOutcome().name(), event.getCausality().name(),
                    event.getActionTaken()
            );
        }
    }

    public record AssessmentView(
            UUID id,
            String assessmentType,
            String conclusion,
            String rationale,
            String assessedBy,
            Instant assessedAt
    ) {
        public static AssessmentView from(SafetyAssessment assessment) {
            return new AssessmentView(
                    assessment.getId(), assessment.getAssessmentType(), assessment.getConclusion(),
                    assessment.getRationale(), assessment.getAssessedBy(), assessment.getAssessedAt()
            );
        }
    }

    public record ReviewView(
            UUID id,
            String reviewer,
            String decision,
            String reviewStage,
            String comments,
            Instant createdAt
    ) {
        public static ReviewView from(CaseReview review) {
            return new ReviewView(
                    review.getId(), review.getReviewer(), review.getDecision().name(),
                    review.getReviewStage(), review.getComments(), review.getCreatedAt()
            );
        }
    }

    public record CaseDetail(
            UUID id,
            String caseNumber,
            UUID drugId,
            String drugName,
            String status,
            String seriousness,
            String severity,
            String outcome,
            LocalDate receivedDate,
            LocalDate initialReportDate,
            String caseType,
            String narrative,
            String assignedTo,
            int followUpCount,
            LocalDate closedDate,
            Double priorityScore,
            String aiSummary,
            String aiModelVersion,
            String aiClassifiedCategory,
            Instant createdAt,
            Instant updatedAt,
            PatientView patient,
            ReporterView reporter,
            List<EventView> adverseEvents,
            List<AssessmentView> assessments,
            List<ReviewView> reviews
    ) {
        public static CaseDetail from(SafetyCase safetyCase, List<SafetyAssessment> assessments, List<CaseReview> reviews) {
            return new CaseDetail(
                    safetyCase.getId(), safetyCase.getCaseNumber(), safetyCase.getDrug().getId(),
                    safetyCase.getDrug().getName(), safetyCase.getStatus().name(),
                    safetyCase.getSeriousness().name(), safetyCase.getSeverity().name(),
                    safetyCase.getOutcome().name(), safetyCase.getReceivedDate(),
                    safetyCase.getInitialReportDate(), safetyCase.getCaseType(), safetyCase.getNarrative(),
                    safetyCase.getAssignedTo(), safetyCase.getFollowUpCount(), safetyCase.getClosedDate(),
                    safetyCase.getPriorityScore(), safetyCase.getAiSummary(), safetyCase.getAiModelVersion(),
                    safetyCase.getAiClassifiedCategory(), safetyCase.getCreatedAt(), safetyCase.getUpdatedAt(),
                    PatientView.from(safetyCase.getPatient()), ReporterView.from(safetyCase.getReporter()),
                    safetyCase.getAdverseEvents().stream().map(EventView::from).toList(),
                    assessments.stream().map(AssessmentView::from).toList(),
                    reviews.stream().map(ReviewView::from).toList()
            );
        }
    }

    public record PatientInput(
            AgeGroup ageGroup,
            Sex sex,
            Double weightKg,
            @Size(max = 80) String country,
            String medicalHistory,
            String concomitantMedications,
            String notes
    ) {
    }

    public record ReporterInput(
            @Size(max = 160) String name,
            ReporterType reporterType,
            @Size(max = 200) String organization,
            @Size(max = 160) String email,
            @Size(max = 40) String phone,
            @Size(max = 80) String country,
            boolean consentToContact
    ) {
    }

    public record CreateCaseRequest(
            @NotNull UUID drugId,
            @NotNull LocalDate receivedDate,
            @NotBlank @Size(min = 10, max = 40000) String narrative,
            @NotNull Seriousness seriousness,
            @NotNull Severity severity,
            @NotNull CaseOutcome outcome,
            @Size(max = 60) String caseType,
            @Size(max = 80) String assignedTo,
            @Valid PatientInput patient,
            @Valid ReporterInput reporter
    ) {
    }

    public record AddEventRequest(
            @NotBlank @Size(max = 200) String eventTerm,
            @Size(max = 40) String meddraCode,
            String description,
            @NotNull Severity severity,
            @NotNull Seriousness seriousness,
            LocalDate onsetDate,
            LocalDate resolutionDate,
            @NotNull CaseOutcome outcome,
            @NotNull Causality causality,
            @Size(max = 300) String actionTaken
    ) {
    }

    public record AssessmentRequest(
            @NotBlank @Size(max = 60) String assessmentType,
            @NotBlank @Size(max = 200) String conclusion,
            String rationale
    ) {
    }

    public record TransitionRequest(
            @NotNull ReviewDecision decision,
            @Size(max = 60) String reviewStage,
            @Size(max = 4000) String comments
    ) {
    }

    public record FollowUpRequest(
            @NotBlank @Size(max = 4000) String comments,
            @Size(max = 80) String assignedTo
    ) {
    }

    public record CaseStatusView(UUID id, String status, String assignedTo, Double priorityScore) {
    }
}
