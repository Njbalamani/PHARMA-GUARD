package com.pharmaguard.api.web;

import com.pharmaguard.api.common.PageResponse;
import com.pharmaguard.api.domain.BatchStatus;
import com.pharmaguard.api.domain.RecallStatus;
import com.pharmaguard.api.dto.BatchDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.BatchService;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService batchService;

    @GetMapping
    public PageResponse<BatchDtos.BatchSummary> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) BatchStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(batchService.search(q, status,
                PageRequest.of(Math.max(page, 0), boundedSize, Sort.by(Sort.Direction.DESC, "expiryDate"))), d -> d);
    }

    @GetMapping("/{id}")
    public BatchDtos.BatchDetail get(@PathVariable UUID id) {
        return batchService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BatchDtos.BatchDetail create(@Valid @RequestBody BatchDtos.CreateBatchRequest request,
                                        @AuthenticationPrincipal AppUser user) {
        return batchService.create(request, user.getUsername());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','QUALITY_OFFICER')")
    public BatchDtos.BatchDetail updateStatus(@PathVariable UUID id,
                                              @Valid @RequestBody BatchDtos.UpdateBatchStatusRequest request) {
        return batchService.updateStatus(id, request.status());
    }

    @PostMapping("/{id}/movements")
    @PreAuthorize("hasAnyRole('ADMIN','QUALITY_OFFICER','PV_SPECIALIST')")
    public BatchDtos.BatchDetail addMovement(@PathVariable UUID id,
                                             @Valid @RequestBody BatchDtos.MovementRequest request,
                                             @AuthenticationPrincipal AppUser user) {
        return batchService.addMovement(id, request, user.getUsername());
    }

    @PostMapping("/{id}/inspections")
    @PreAuthorize("hasAnyRole('ADMIN','QUALITY_OFFICER')")
    public BatchDtos.BatchDetail addInspection(@PathVariable UUID id,
                                               @Valid @RequestBody BatchDtos.InspectionRequest request) {
        return batchService.addInspection(id, request);
    }

    @PostMapping("/{id}/recalls")
    @PreAuthorize("hasAnyRole('ADMIN','QUALITY_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BatchDtos.BatchDetail initiateRecall(@PathVariable UUID id,
                                                @Valid @RequestBody BatchDtos.RecallRequest request) {
        return batchService.initiateRecall(id, request);
    }

    @PatchMapping("/recalls/{recallId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','QUALITY_OFFICER')")
    public BatchDtos.RecallView updateRecallStatus(@PathVariable UUID recallId,
                                                   @Valid @RequestBody BatchDtos.UpdateRecallStatusRequest request) {
        return batchService.updateRecallStatus(recallId, request.status(), request.quantityRecovered());
    }
}
