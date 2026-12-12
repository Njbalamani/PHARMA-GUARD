package com.pharmaguard.api.service;

import com.pharmaguard.api.client.AiClient;
import com.pharmaguard.api.common.SafetyNotes;
import com.pharmaguard.api.domain.BatchStatus;
import com.pharmaguard.api.domain.CaseStatus;
import com.pharmaguard.api.domain.ReportStatus;
import com.pharmaguard.api.domain.Seriousness;
import com.pharmaguard.api.domain.Severity;
import com.pharmaguard.api.domain.SignalStatus;
import com.pharmaguard.api.dto.AnalyticsDtos;
import com.pharmaguard.api.repo.AdverseEventRepository;
import com.pharmaguard.api.repo.DrugBatchRepository;
import com.pharmaguard.api.repo.DrugInteractionRepository;
import com.pharmaguard.api.repo.DrugRepository;
import com.pharmaguard.api.repo.QualityInspectionRepository;
import com.pharmaguard.api.repo.RegulatoryReportRepository;
import com.pharmaguard.api.repo.SafetyCaseRepository;
import com.pharmaguard.api.repo.SafetySignalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final DrugRepository drugRepository;
    private final SafetyCaseRepository caseRepository;
    private final DrugBatchRepository batchRepository;
    private final SafetySignalRepository signalRepository;
    private final DrugInteractionRepository interactionRepository;
    private final RegulatoryReportRepository reportRepository;
    private final QualityInspectionRepository inspectionRepository;
    private final AdverseEventRepository eventRepository;
    private final AiClient aiClient;

    @Transactional(readOnly = true)
    public AnalyticsDtos.Dashboard dashboard() {
        long totalCases = caseRepository.count();
        long openCases = countCases(CaseStatus.DRAFT) + countCases(CaseStatus.SUBMITTED)
                + countCases(CaseStatus.UNDER_REVIEW) + countCases(CaseStatus.NEEDS_INFO)
                + countCases(CaseStatus.APPROVED);
        long reportsPending = reportRepository.countByStatus(ReportStatus.DRAFT)
                + reportRepository.countByStatus(ReportStatus.UNDER_REVIEW)
                + reportRepository.countByStatus(ReportStatus.APPROVED);

        List<AnalyticsDtos.MonthlyPoint> monthly = monthlyPoints();
        List<AnalyticsDtos.DrugCount> topDrugs = caseRepository.topDrugsByCaseCount(PageRequest.of(0, 6)).stream()
                .map(row -> new AnalyticsDtos.DrugCount((UUID) row[0], (String) row[1], ((Number) row[2]).longValue()))
                .toList();
        List<AnalyticsDtos.NameValue> topReactions = eventRepository.topEventTerms(PageRequest.of(0, 8)).stream()
                .map(row -> new AnalyticsDtos.NameValue((String) row[0], ((Number) row[1]).longValue()))
                .toList();
        List<AnalyticsDtos.ManufacturerCount> manufacturerCases = caseRepository.casesByManufacturer().stream()
                .map(row -> new AnalyticsDtos.ManufacturerCount((String) row[0], ((Number) row[1]).longValue()))
                .toList();
        List<AnalyticsDtos.RecentCase> recentCases = caseRepository.findRecent(PageRequest.of(0, 6)).stream()
                .map(c -> new AnalyticsDtos.RecentCase(c.getId(), c.getCaseNumber(), c.getDrug().getName(),
                        c.getStatus().name(), c.getSeverity().name(), c.getCreatedAt()))
                .toList();

        List<AnalyticsDtos.NameValue> signalStatus = new ArrayList<>();
        for (SignalStatus status : SignalStatus.values()) {
            signalStatus.add(new AnalyticsDtos.NameValue(status.name(), signalRepository.countByStatus(status)));
        }

        return new AnalyticsDtos.Dashboard(
                drugRepository.count(),
                drugRepository.countByStatus(com.pharmaguard.api.domain.DrugStatus.ACTIVE),
                totalCases,
                openCases,
                caseRepository.countBySeriousness(Seriousness.SERIOUS),
                batchRepository.count(),
                batchRepository.countByExpiryDateBefore(LocalDate.now()),
                batchRepository.countByStatus(BatchStatus.RECALLED),
                signalRepository.count(),
                signalRepository.countByStatus(SignalStatus.NEW) + signalRepository.countByStatus(SignalStatus.UNDER_REVIEW),
                signalRepository.countByAiGeneratedTrue(),
                interactionRepository.countByValidatedTrue(),
                reportsPending,
                averageProcessingDays(),
                severityDistribution(),
                statusDistribution(),
                outcomeDistribution(),
                qualityDistribution(),
                signalStatus,
                monthly,
                topDrugs,
                topReactions,
                manufacturerCases,
                recentCases,
                SafetyNotes.DATA_NOTE,
                SafetyNotes.AI_DISCLAIMER
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> trendAnalysis() {
        List<AnalyticsDtos.MonthlyPoint> monthly = monthlyPoints();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("series", monthly);
        List<Map<String, Object>> payload = new ArrayList<>();
        for (AnalyticsDtos.MonthlyPoint point : monthly) {
            payload.add(Map.of("period", point.period(), "value", point.cases()));
        }
        try {
            Map<String, Object> ai = aiClient.trendAnalysis(payload, "safety_cases");
            response.put("ai_analysis", ai);
        } catch (RuntimeException ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("available", false);
            error.put("message", ex.getMessage());
            response.put("ai_analysis", error);
        }
        response.put("disclaimer", SafetyNotes.AI_DISCLAIMER);
        return response;
    }

    private long countCases(CaseStatus status) {
        return caseRepository.countByStatus(status);
    }

    private List<AnalyticsDtos.MonthlyPoint> monthlyPoints() {
        YearMonth now = YearMonth.now();
        Map<YearMonth, long[]> buckets = new LinkedHashMap<>();
        for (int i = 11; i >= 0; i--) {
            buckets.put(now.minusMonths(i), new long[]{0, 0});
        }
        for (Object[] row : caseRepository.caseTimelineProjection()) {
            LocalDate received = (LocalDate) row[0];
            if (received == null) {
                continue;
            }
            YearMonth month = YearMonth.from(received);
            long[] bucket = buckets.get(month);
            if (bucket == null) {
                continue;
            }
            bucket[0]++;
            Seriousness seriousness = (Seriousness) row[2];
            if (seriousness == Seriousness.SERIOUS) {
                bucket[1]++;
            }
        }
        List<AnalyticsDtos.MonthlyPoint> points = new ArrayList<>();
        buckets.forEach((month, values) -> points.add(new AnalyticsDtos.MonthlyPoint(month.toString(), values[0], values[1])));
        return points;
    }

    private double averageProcessingDays() {
        double totalDays = 0;
        int closed = 0;
        for (Object[] row : caseRepository.caseTimelineProjection()) {
            LocalDate receivedDate = (LocalDate) row[0];
            LocalDate closedDate = (LocalDate) row[4];
            if (receivedDate != null && closedDate != null && !closedDate.isBefore(receivedDate)) {
                totalDays += Duration.between(
                        receivedDate.atStartOfDay().toInstant(ZoneOffset.UTC),
                        closedDate.atStartOfDay().toInstant(ZoneOffset.UTC)).toMinutes() / 1440.0;
                closed++;
            }
        }
        return closed == 0 ? 0.0 : Math.round(totalDays / closed * 10.0) / 10.0;
    }

    private List<AnalyticsDtos.NameValue> severityDistribution() {
        Map<Severity, Long> values = new EnumMap<>(Severity.class);
        for (Object[] row : caseRepository.countBySeverity()) {
            values.put((Severity) row[0], ((Number) row[1]).longValue());
        }
        List<AnalyticsDtos.NameValue> result = new ArrayList<>();
        for (Severity severity : Severity.values()) {
            result.add(new AnalyticsDtos.NameValue(severity.name(), values.getOrDefault(severity, 0L)));
        }
        return result;
    }

    private List<AnalyticsDtos.NameValue> statusDistribution() {
        return caseRepository.countGroupedByStatus().stream()
                .map(row -> new AnalyticsDtos.NameValue(((CaseStatus) row[0]).name(), ((Number) row[1]).longValue()))
                .toList();
    }

    private List<AnalyticsDtos.NameValue> outcomeDistribution() {
        return caseRepository.countByOutcome().stream()
                .map(row -> new AnalyticsDtos.NameValue(row[0].toString(), ((Number) row[1]).longValue()))
                .toList();
    }

    private List<AnalyticsDtos.NameValue> qualityDistribution() {
        return inspectionRepository.countGroupedByResult().stream()
                .map(row -> new AnalyticsDtos.NameValue(row[0].toString(), ((Number) row[1]).longValue()))
                .toList();
    }
}
