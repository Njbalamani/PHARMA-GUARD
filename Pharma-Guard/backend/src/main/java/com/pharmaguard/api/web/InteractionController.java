package com.pharmaguard.api.web;

import com.pharmaguard.api.common.PageResponse;
import com.pharmaguard.api.dto.InteractionDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.InteractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/interactions")
@RequiredArgsConstructor
public class InteractionController {

    private final InteractionService interactionService;

    @GetMapping
    public PageResponse<InteractionDtos.InteractionView> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(interactionService.search(q, PageRequest.of(Math.max(page, 0), boundedSize)), d -> d);
    }

    @GetMapping("/check")
    public InteractionDtos.CheckResponse check(@RequestParam UUID drugAId, @RequestParam UUID drugBId) {
        return interactionService.check(drugAId, drugBId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    @ResponseStatus(HttpStatus.CREATED)
    public InteractionDtos.InteractionView create(@Valid @RequestBody InteractionDtos.CreateInteractionRequest request,
                                                  @AuthenticationPrincipal AppUser user) {
        return interactionService.create(request, user.getUsername());
    }
}
