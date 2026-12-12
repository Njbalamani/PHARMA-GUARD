package com.pharmaguard.api.web;

import com.pharmaguard.api.common.PageResponse;
import com.pharmaguard.api.domain.ReportStatus;
import com.pharmaguard.api.dto.ReportDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping
    public PageResponse<ReportDtos.ReportView> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(reportService.search(q, status,
                PageRequest.of(Math.max(page, 0), boundedSize, Sort.by(Sort.Direction.DESC, "createdAt"))), d -> d);
    }

    @GetMapping("/case/{caseId}")
    public List<ReportDtos.ReportView> byCase(@PathVariable UUID caseId) {
        return reportService.byCase(caseId);
    }

    @PostMapping("/case/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportDtos.ReportView create(@PathVariable UUID caseId,
                                        @Valid @RequestBody ReportDtos.CreateReportRequest request,
                                        @AuthenticationPrincipal AppUser user) {
        return reportService.create(caseId, request, user.getUsername());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public ReportDtos.ReportView updateStatus(@PathVariable UUID id,
                                              @Valid @RequestBody ReportDtos.UpdateReportRequest request,
                                              @AuthenticationPrincipal AppUser user) {
        return reportService.updateStatus(id, request, user.getUsername());
    }
}
