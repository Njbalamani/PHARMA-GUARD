package com.pharmaguard.api.service;

import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.domain.CaseOutcome;
import com.pharmaguard.api.domain.RegulatoryReport;
import com.pharmaguard.api.domain.ReportStatus;
import com.pharmaguard.api.domain.SafetyCase;
import com.pharmaguard.api.dto.ReportDtos;
import com.pharmaguard.api.repo.RegulatoryReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final RegulatoryReportRepository reportRepository;
    private final CaseService caseService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<ReportDtos.ReportView> search(String q, ReportStatus status, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return reportRepository.search(query, status, pageable).map(ReportDtos.ReportView::from);
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.ReportView> byCase(UUID caseId) {
        caseService.requireCase(caseId);
        return reportRepository.findBySafetyCaseIdOrderByCreatedAtDesc(caseId).stream()
                .map(ReportDtos.ReportView::from)
                .toList();
    }

    @Transactional
    public ReportDtos.ReportView create(UUID caseId, ReportDtos.CreateReportRequest request, String actor) {
        SafetyCase safetyCase = caseService.requireCase(caseId);
        if (safetyCase.getAdverseEvents().isEmpty()) {
            throw new BusinessRuleException("A regulatory report requires at least one adverse event on the case");
        }
        RegulatoryReport report = new RegulatoryReport();
        report.setSafetyCase(safetyCase);
        report.setReportNumber(generateReportNumber());
        report.setReportType(request.reportType());
        report.setStatus(ReportStatus.DRAFT);
        report.setRegulatoryAuthority(request.regulatoryAuthority());
        report.setDueDate(request.dueDate());
        report.setContentSummary(buildSummary(safetyCase));
        report.setNotes(request.notes());
        RegulatoryReport saved = reportRepository.save(report);
        auditService.record("REPORT_CREATED", "RegulatoryReport", saved.getId().toString(),
                "Created " + saved.getReportNumber() + " (" + saved.getReportType() + ") for case " + safetyCase.getCaseNumber());
        return ReportDtos.ReportView.from(saved);
    }

    @Transactional
    public ReportDtos.ReportView updateStatus(UUID reportId, ReportDtos.UpdateReportRequest request, String actor) {
        RegulatoryReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("Regulatory report not found"));
        transition(report, request.status());
        report.setStatus(request.status());
        if (request.status() == ReportStatus.APPROVED) {
            report.setApprovedBy(actor);
        }
        if (request.status() == ReportStatus.SUBMITTED) {
            report.setSubmittedAt(LocalDate.now());
        }
        if (request.notes() != null) {
            report.setNotes(request.notes());
        }
        report.setContentVersion(report.getContentVersion() + 1);
        reportRepository.save(report);
        auditService.record("REPORT_STATUS_CHANGED", "RegulatoryReport", reportId.toString(),
                "Report " + report.getReportNumber() + " status set to " + request.status());
        return ReportDtos.ReportView.from(report);
    }

    private void transition(RegulatoryReport report, ReportStatus target) {
        ReportStatus current = report.getStatus();
        boolean allowed = switch (current) {
            case DRAFT -> target == ReportStatus.UNDER_REVIEW;
            case UNDER_REVIEW -> target == ReportStatus.APPROVED || target == ReportStatus.DRAFT;
            case APPROVED -> target == ReportStatus.SUBMITTED || target == ReportStatus.UNDER_REVIEW;
            case SUBMITTED -> target == ReportStatus.ACKNOWLEDGED;
            case ACKNOWLEDGED -> false;
        };
        if (!allowed) {
            throw new BusinessRuleException("Invalid report workflow transition from " + current + " to " + target);
        }
    }

    private String buildSummary(SafetyCase safetyCase) {
        String terms = safetyCase.getAdverseEvents().stream()
                .map(event -> event.getEventTerm())
                .distinct()
                .collect(Collectors.joining(", "));
        String outcome = safetyCase.getOutcome() == CaseOutcome.UNKNOWN ? "not recorded" : safetyCase.getOutcome().name();
        return "Structured case draft for regulatory preparation. Case " + safetyCase.getCaseNumber()
                + " | Suspected product: " + safetyCase.getDrug().getName()
                + " (" + safetyCase.getDrug().getDrugCode() + ")"
                + " | Received: " + safetyCase.getReceivedDate()
                + " | Seriousness: " + safetyCase.getSeriousness()
                + " | Severity: " + safetyCase.getSeverity()
                + " | Outcome: " + outcome
                + " | Reported events: " + (terms.isBlank() ? "none recorded" : terms)
                + ". This summary is assembled from recorded structured fields only. It does not assert causality, "
                + "medical conclusions or regulatory approval, and requires qualified review before submission.";
    }

    private String generateReportNumber() {
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = "RR-" + LocalDate.now().getYear() + "-"
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(1, 100000));
            if (!reportRepository.existsByReportNumber(candidate)) {
                return candidate;
            }
        }
        return "RR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
