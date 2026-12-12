package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.ReportStatus;
import com.pharmaguard.api.domain.ReportType;
import com.pharmaguard.api.domain.RegulatoryReport;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record ReportView(
            UUID id,
            UUID caseId,
            String caseNumber,
            String reportNumber,
            String reportType,
            String status,
            String regulatoryAuthority,
            LocalDate dueDate,
            LocalDate submittedAt,
            String approvedBy,
            String contentSummary,
            int version,
            String notes,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static ReportView from(RegulatoryReport report) {
            return new ReportView(
                    report.getId(), report.getSafetyCase().getId(), report.getSafetyCase().getCaseNumber(),
                    report.getReportNumber(), report.getReportType().name(), report.getStatus().name(),
                    report.getRegulatoryAuthority(), report.getDueDate(), report.getSubmittedAt(),
                    report.getApprovedBy(), report.getContentSummary(), report.getContentVersion(), report.getNotes(),
                    report.getCreatedAt(), report.getUpdatedAt()
            );
        }
    }

    public record CreateReportRequest(
            @NotNull ReportType reportType,
            @NotBlank @Size(max = 160) String regulatoryAuthority,
            LocalDate dueDate,
            @Size(max = 4000) String notes
    ) {
    }

    public record UpdateReportRequest(
            @NotNull ReportStatus status,
            @Size(max = 4000) String notes
    ) {
    }
}
