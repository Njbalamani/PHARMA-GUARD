package com.pharmaguard.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AiDtos {

    private AiDtos() {
    }

    public record ClassifyRequest(@NotBlank @Size(min = 3, max = 20000) String text) {
    }

    public record SummarizeTextRequest(
            @NotBlank @Size(min = 3, max = 40000) String narrative,
            Integer maxSentences
    ) {
    }

    public record TrendPointInput(@NotBlank String period, @NotBlank String value) {
    }

    public record GenerateSignalRequest(
            @NotBlank String drugId,
            int drugTotalCases,
            java.util.List<EventCount> events,
            java.util.List<EventCount> backgroundEvents,
            int totalBackgroundCases,
            Integer minCases,
            boolean persist
    ) {
    }

    public record EventCount(@NotBlank String term, int count) {
    }

    public record PrioritizeRequest(
            String seriousness,
            String severity,
            String outcome,
            String ageGroup,
            boolean hospitalization,
            boolean hasSignal,
            int followUpCount,
            String narrative
    ) {
    }
}
