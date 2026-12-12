package com.pharmaguard.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record NameValue(String name, long value) {
    }

    public record MonthlyPoint(String period, long cases, long serious) {
    }

    public record DrugCount(UUID drugId, String name, long cases) {
    }

    public record ManufacturerCount(String name, long cases) {
    }

    public record RecentCase(
            UUID id,
            String caseNumber,
            String drugName,
            String status,
            String severity,
            Instant createdAt
    ) {
    }

    public record Dashboard(
            long totalDrugs,
            long activeDrugs,
            long totalCases,
            long openCases,
            long seriousCases,
            long totalBatches,
            long expiredBatches,
            long recalledBatches,
            long totalSignals,
            long openSignals,
            long aiGeneratedSignals,
            long validatedInteractions,
            long reportsPending,
            double avgCaseProcessingDays,
            List<NameValue> severityDistribution,
            List<NameValue> statusDistribution,
            List<NameValue> outcomeDistribution,
            List<NameValue> batchQuality,
            List<NameValue> signalStatus,
            List<MonthlyPoint> monthlyTrend,
            List<DrugCount> topDrugs,
            List<NameValue> topReactions,
            List<ManufacturerCount> manufacturerCases,
            List<RecentCase> recentCases,
            String dataNote,
            String aiDisclaimer
    ) {
    }

    public record TrendResponse(
            List<MonthlyPoint> series,
            String aiAnalysis,
            String disclaimer
    ) {
    }
}
