package com.pharmaguard.api.web;

import com.pharmaguard.api.common.PageResponse;
import com.pharmaguard.api.domain.DrugStatus;
import com.pharmaguard.api.dto.DrugDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.DocumentService;
import com.pharmaguard.api.service.DrugService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/drugs")
@RequiredArgsConstructor
public class DrugController {

    private final DrugService drugService;
    private final DocumentService documentService;

    @GetMapping
    public PageResponse<DrugDtos.DrugSummary> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) DrugStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(drugService.search(q, status, PageRequest.of(Math.max(page, 0), boundedSize)), d -> d);
    }

    @GetMapping("/options")
    public List<DrugDtos.DrugSummary> options() {
        return drugService.options();
    }

    @GetMapping("/{id}")
    public DrugDtos.DrugDetail get(@PathVariable UUID id) {
        return drugService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    @ResponseStatus(HttpStatus.CREATED)
    public DrugDtos.DrugDetail create(@Valid @RequestBody DrugDtos.DrugRequest request,
                                      @AuthenticationPrincipal AppUser user) {
        return drugService.create(request, user.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST')")
    public DrugDtos.DrugDetail update(@PathVariable UUID id,
                                      @Valid @RequestBody DrugDtos.DrugRequest request,
                                      @RequestParam(required = false) String changeSummary,
                                      @AuthenticationPrincipal AppUser user) {
        return drugService.update(id, request, user.getUsername(), changeSummary);
    }

    @GetMapping("/{id}/versions")
    public List<DrugDtos.VersionView> versions(@PathVariable UUID id) {
        return drugService.versions(id);
    }

    @GetMapping("/{id}/documents")
    public List<DrugDtos.DocumentView> documents(@PathVariable UUID id) {
        return documentService.list(id);
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER')")
    @ResponseStatus(HttpStatus.CREATED)
    public DrugDtos.DocumentView upload(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String description,
            @AuthenticationPrincipal AppUser user
    ) {
        return documentService.upload(id, file, category, description, user.getUsername());
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID documentId) {
        DocumentService.Download download = documentService.download(documentId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.resource());
    }

    @DeleteMapping("/documents/{documentId}")
    @PreAuthorize("hasAnyRole('ADMIN','PV_SPECIALIST','QUALITY_OFFICER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(@PathVariable UUID documentId) {
        documentService.delete(documentId);
    }
}
