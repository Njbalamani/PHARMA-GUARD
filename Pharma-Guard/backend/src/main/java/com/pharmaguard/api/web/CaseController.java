package com.pharmaguard.api.web;

import com.pharmaguard.api.common.PageResponse;
import com.pharmaguard.api.domain.CaseStatus;
import com.pharmaguard.api.dto.CaseDtos;
import com.pharmaguard.api.dto.ReportDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.CaseService;
import com.pharmaguard.api.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/cases")
@RequiredArgsConstructor
public class CaseController {

    private final CaseService caseService;
    private final ReportService reportService;

    @GetMapping
    public PageResponse<CaseDtos.CaseSummary> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CaseStatus status,
            @RequestParam(required = false) UUID drugId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(caseService.search(q, status, drugId,
                PageRequest.of(Math.max(page, 0), boundedSize, Sort.by(Sort.Direction.DESC, "createdAt"))), d -> d);
    }

    @GetMapping("/{id}")
    public CaseDtos.CaseDetail get(@PathVariable UUID id) {
        return caseService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public CaseDtos.CaseDetail create(@Valid @RequestBody CaseDtos.CreateCaseRequest request,
                                      @AuthenticationPrincipal AppUser user) {
        return caseService.create(request, user.getUsername());
    }

    @PostMapping("/{id}/events")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER')")
    public CaseDtos.CaseDetail addEvent(@PathVariable UUID id,
                                        @Valid @RequestBody CaseDtos.AddEventRequest request) {
        return caseService.addEvent(id, request);
    }

    @PostMapping("/{id}/assessments")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.CaseDetail addAssessment(@PathVariable UUID id,
                                             @Valid @RequestBody CaseDtos.AssessmentRequest request,
                                             @AuthenticationPrincipal AppUser user) {
        return caseService.addAssessment(id, request, user.getUsername());
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.CaseDetail submit(@PathVariable UUID id, @AuthenticationPrincipal AppUser user) {
        return caseService.submit(id, user.getUsername());
    }

    @PostMapping("/{id}/start-review")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.CaseDetail startReview(@PathVariable UUID id, @AuthenticationPrincipal AppUser user) {
        return caseService.startReview(id, user.getUsername());
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.CaseDetail review(@PathVariable UUID id,
                                      @Valid @RequestBody CaseDtos.TransitionRequest request,
                                      @AuthenticationPrincipal AppUser user) {
        return caseService.review(id, request, user.getUsername());
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.CaseDetail close(@PathVariable UUID id, @AuthenticationPrincipal AppUser user) {
        return caseService.close(id, user.getUsername());
    }

    @PostMapping("/{id}/follow-up")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.CaseDetail followUp(@PathVariable UUID id,
                                        @Valid @RequestBody CaseDtos.FollowUpRequest request,
                                        @AuthenticationPrincipal AppUser user) {
        return caseService.followUp(id, request, user.getUsername());
    }

    @GetMapping("/{id}/patient")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.PatientSensitiveView patient(@PathVariable UUID id) {
        return caseService.patient(id);
    }

    @GetMapping("/{id}/reporter")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public CaseDtos.ReporterSensitiveView reporter(@PathVariable UUID id) {
        return caseService.reporter(id);
    }

    @PostMapping("/{id}/ai/classify")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER','RESEARCHER')")
    public Map<String, Object> classify(@PathVariable UUID id) {
        return caseService.classifyWithAi(id);
    }

    @PostMapping("/{id}/ai/summarize")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER','RESEARCHER')")
    public Map<String, Object> summarize(@PathVariable UUID id) {
        return caseService.summarizeWithAi(id);
    }

    @PostMapping("/{id}/ai/prioritize")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER','RESEARCHER')")
    public Map<String, Object> prioritize(@PathVariable UUID id) {
        return caseService.prioritizeWithAi(id);
    }

    @PostMapping("/{id}/ai/duplicates")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER','RESEARCHER')")
    public Map<String, Object> duplicates(@PathVariable UUID id) {
        return caseService.duplicateCheck(id);
    }

    @GetMapping("/{id}/reports")
    public List<ReportDtos.ReportView> reports(@PathVariable UUID id) {
        return reportService.byCase(id);
    }
}
