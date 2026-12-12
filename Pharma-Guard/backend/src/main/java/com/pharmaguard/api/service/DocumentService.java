package com.pharmaguard.api.service;

import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.DrugDocument;
import com.pharmaguard.api.dto.DrugDtos;
import com.pharmaguard.api.repo.DrugDocumentRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/png", "image/jpeg");

    private final DrugDocumentRepository documentRepository;
    private final DrugService drugService;
    private final AuditService auditService;

    @Value("${pharmaguard.upload-dir}")
    private String uploadDir;

    private Path root;

    @PostConstruct
    void initialize() throws IOException {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    @Transactional
    public DrugDtos.DocumentView upload(UUID drugId, MultipartFile file, String category, String description, String actor) {
        Drug drug = drugService.requireDrug(drugId);
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("A non-empty file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessRuleException("File exceeds the 10MB upload limit");
        }
        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new BusinessRuleException("Only PDF, PNG and JPEG documents are accepted");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessRuleException("Unable to read uploaded file");
        }
        verifyMagicBytes(contentType, bytes);
        String displayName = sanitize(file.getOriginalFilename());
        String extension = switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            default -> ".jpg";
        };
        String storedName = UUID.randomUUID() + extension;
        Path target = root.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessRuleException("Invalid storage path");
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessRuleException("Unable to store uploaded file");
        }
        DrugDocument document = new DrugDocument();
        document.setDrug(drug);
        document.setFileName(displayName);
        document.setStoredName(storedName);
        document.setContentType(contentType);
        document.setSizeBytes(bytes.length);
        document.setSha256(sha256(bytes));
        document.setCategory(category);
        document.setDescription(description);
        document.setUploadedBy(actor);
        DrugDocument saved = documentRepository.save(document);
        auditService.record("DOCUMENT_UPLOADED", "DrugDocument", saved.getId().toString(),
                "Uploaded " + displayName + " for drug " + drug.getDrugCode());
        return DrugDtos.DocumentView.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DrugDtos.DocumentView> list(UUID drugId) {
        drugService.requireDrug(drugId);
        return documentRepository.findByDrugIdOrderByCreatedAtDesc(drugId).stream()
                .map(DrugDtos.DocumentView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Download download(UUID documentId) {
        DrugDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));
        Path path = root.resolve(document.getStoredName()).normalize();
        if (!path.startsWith(root)) {
            throw new BusinessRuleException("Invalid document path");
        }
        try {
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new NotFoundException("Stored document file is missing");
            }
            return new Download(resource, document.getContentType(), document.getFileName());
        } catch (MalformedURLException ex) {
            throw new NotFoundException("Stored document file is missing");
        }
    }

    @Transactional
    public void delete(UUID documentId) {
        DrugDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found"));
        Path path = root.resolve(document.getStoredName()).normalize();
        if (path.startsWith(root)) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ex) {
                log.warn("Unable to delete stored document {}", documentId, ex);
            }
        }
        documentRepository.delete(document);
        auditService.record("DOCUMENT_DELETED", "DrugDocument", documentId.toString(),
                "Deleted document " + document.getFileName());
    }

    private void verifyMagicBytes(String contentType, byte[] bytes) {
        if (bytes.length < 4) {
            throw new BusinessRuleException("File content is too small to be a valid document");
        }
        switch (contentType) {
            case "application/pdf" -> {
                if (bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D' || bytes[3] != 'F') {
                    throw new BusinessRuleException("File content does not match a PDF document");
                }
            }
            case "image/png" -> {
                if ((bytes[0] & 0xFF) != 0x89 || bytes[1] != 'P' || bytes[2] != 'N' || bytes[3] != 'G') {
                    throw new BusinessRuleException("File content does not match a PNG image");
                }
            }
            case "image/jpeg" -> {
                if ((bytes[0] & 0xFF) != 0xFF || (bytes[1] & 0xFF) != 0xD8 || (bytes[2] & 0xFF) != 0xFF) {
                    throw new BusinessRuleException("File content does not match a JPEG image");
                }
            }
            default -> throw new BusinessRuleException("Unsupported document type");
        }
    }

    private String sanitize(String original) {
        if (original == null || original.isBlank()) {
            return "document";
        }
        String base = original.replace("\\", "/");
        base = base.substring(base.lastIndexOf('/') + 1);
        base = base.replaceAll("[\\p{Cntrl}]", "").trim();
        if (base.isBlank()) {
            return "document";
        }
        return base.length() > 200 ? base.substring(0, 200) : base;
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public record Download(Resource resource, String contentType, String fileName) {
    }
}
