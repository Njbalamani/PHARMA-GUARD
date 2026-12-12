package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.SafetySignal;
import com.pharmaguard.api.domain.SignalStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class SignalDtos {

    private SignalDtos() {
    }

    public record SignalView(
            UUID id,
            String signalCode,
            UUID drugId,
            String drugName,
            String title,
            String description,
            String source,
            String status,
            int caseCount,
            Double prr,
            Double chiSquare,
            Instant detectedAt,
            String reviewedBy,
            boolean aiGenerated,
            String aiModelVersion,
            String explanation,
            String notes
    ) {
        public static SignalView from(SafetySignal signal) {
            return new SignalView(
                    signal.getId(), signal.getSignalCode(),
                    signal.getDrug() != null ? signal.getDrug().getId() : null,
                    signal.getDrug() != null ? signal.getDrug().getName() : null,
                    signal.getTitle(), signal.getDescription(), signal.getSource(), signal.getStatus().name(),
                    signal.getCaseCount(), signal.getPrr(), signal.getChiSquare(), signal.getDetectedAt(),
                    signal.getReviewedBy(), signal.isAiGenerated(), signal.getAiModelVersion(),
                    signal.getExplanation(), signal.getNotes()
            );
        }
    }

    public record UpdateSignalRequest(
            @NotNull SignalStatus status,
            @Size(max = 4000) String notes
    ) {
    }
}
