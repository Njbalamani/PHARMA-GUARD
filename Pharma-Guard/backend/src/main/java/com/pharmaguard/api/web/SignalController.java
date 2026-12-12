package com.pharmaguard.api.web;

import com.pharmaguard.api.common.PageResponse;
import com.pharmaguard.api.domain.SignalStatus;
import com.pharmaguard.api.dto.AiDtos;
import com.pharmaguard.api.dto.SignalDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.SignalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/signals")
@RequiredArgsConstructor
public class SignalController {

    private final SignalService signalService;

    @GetMapping
    public PageResponse<SignalDtos.SignalView> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) SignalStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(signalService.search(q, status,
                PageRequest.of(Math.max(page, 0), boundedSize, Sort.by(Sort.Direction.DESC, "detectedAt"))), d -> d);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public SignalDtos.SignalView update(@PathVariable UUID id,
                                        @Valid @RequestBody SignalDtos.UpdateSignalRequest request,
                                        @AuthenticationPrincipal AppUser user) {
        return signalService.update(id, request, user.getUsername());
    }

    @PostMapping("/analyze")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','RESEARCHER')")
    public Map<String, Object> analyze(@Valid @RequestBody AiDtos.GenerateSignalRequest request,
                                       @AuthenticationPrincipal AppUser user) {
        return signalService.analyze(request, user.getUsername());
    }
}
