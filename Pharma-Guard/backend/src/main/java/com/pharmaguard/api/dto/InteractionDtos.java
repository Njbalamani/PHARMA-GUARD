package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.DrugInteraction;
import com.pharmaguard.api.domain.InteractionSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class InteractionDtos {

    private InteractionDtos() {
    }

    public record InteractionView(
            UUID id,
            UUID drugAId,
            String drugAName,
            UUID drugBId,
            String drugBName,
            String severity,
            String mechanism,
            String evidenceSummary,
            String sourceDataset,
            String sourceReference,
            boolean validated,
            String reviewedBy,
            Instant reviewedAt,
            Instant updatedAt
    ) {
        public static InteractionView from(DrugInteraction interaction) {
            return new InteractionView(
                    interaction.getId(),
                    interaction.getDrugA().getId(), interaction.getDrugA().getName(),
                    interaction.getDrugB().getId(), interaction.getDrugB().getName(),
                    interaction.getSeverity().name(), interaction.getMechanism(),
                    interaction.getEvidenceSummary(), interaction.getSourceDataset(),
                    interaction.getSourceReference(), interaction.isValidated(),
                    interaction.getReviewedBy(), interaction.getReviewedAt(), interaction.getUpdatedAt()
            );
        }
    }

    public record CheckResponse(
            boolean found,
            List<InteractionView> interactions,
            List<String> warnings,
            String disclaimer
    ) {
    }

    public record CreateInteractionRequest(
            @NotNull UUID drugAId,
            @NotNull UUID drugBId,
            @NotNull InteractionSeverity severity,
            @Size(max = 4000) String mechanism,
            @Size(max = 4000) String evidenceSummary,
            @NotBlank @Size(max = 200) String sourceDataset,
            @Size(max = 500) String sourceReference,
            boolean validated
    ) {
    }
}
