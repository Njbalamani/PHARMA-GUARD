package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.ActiveIngredient;
import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.DrugClassification;
import com.pharmaguard.api.domain.DrugDocument;
import com.pharmaguard.api.domain.DrugManufacturer;
import com.pharmaguard.api.domain.DrugStatus;
import com.pharmaguard.api.domain.DrugVersion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DrugDtos {

    private DrugDtos() {
    }

    public record IngredientView(
            UUID id,
            String name,
            String casNumber,
            String typicalStrength,
            boolean controlledSubstance,
            String description
    ) {
        public static IngredientView from(ActiveIngredient ingredient) {
            return new IngredientView(
                    ingredient.getId(), ingredient.getName(), ingredient.getCasNumber(),
                    ingredient.getTypicalStrength(), ingredient.isControlledSubstance(), ingredient.getDescription()
            );
        }
    }

    public record IngredientRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 40) String casNumber,
            @Size(max = 120) String typicalStrength,
            boolean controlledSubstance,
            String description
    ) {
    }

    public record ManufacturerView(
            UUID id,
            String name,
            String country,
            String contactEmail,
            String contactPhone,
            String licenseNumber,
            String website,
            boolean active
    ) {
        public static ManufacturerView from(DrugManufacturer manufacturer) {
            return new ManufacturerView(
                    manufacturer.getId(), manufacturer.getName(), manufacturer.getCountry(),
                    manufacturer.getContactEmail(), manufacturer.getContactPhone(), manufacturer.getLicenseNumber(),
                    manufacturer.getWebsite(), manufacturer.isActive()
            );
        }
    }

    public record ManufacturerRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 80) String country,
            String address,
            @Size(max = 160) String contactEmail,
            @Size(max = 40) String contactPhone,
            @Size(max = 80) String licenseNumber,
            @Size(max = 200) String website,
            String notes,
            boolean active
    ) {
    }

    public record DrugSummary(
            UUID id,
            String drugCode,
            String name,
            String brandName,
            String therapeuticCategory,
            String dosageForm,
            String strength,
            String status,
            String classification,
            String manufacturerName,
            int catalogVersion,
            Instant createdAt
    ) {
        public static DrugSummary from(Drug drug) {
            return new DrugSummary(
                    drug.getId(), drug.getDrugCode(), drug.getName(), drug.getBrandName(),
                    drug.getTherapeuticCategory(), drug.getDosageForm(), drug.getStrength(),
                    drug.getStatus().name(), drug.getClassification().name(),
                    drug.getManufacturer() != null ? drug.getManufacturer().getName() : null,
                    drug.getCatalogVersion(), drug.getCreatedAt()
            );
        }
    }

    public record DrugDetail(
            UUID id,
            String drugCode,
            String name,
            String brandName,
            String genericName,
            String description,
            String dosageForm,
            String strength,
            String route,
            String therapeuticCategory,
            String classification,
            String status,
            String approvalNumber,
            LocalDate approvalDate,
            String safetyInformation,
            String storageConditions,
            int catalogVersion,
            String createdBy,
            Instant createdAt,
            Instant updatedAt,
            ManufacturerView manufacturer,
            List<IngredientView> activeIngredients
    ) {
        public static DrugDetail from(Drug drug) {
            return new DrugDetail(
                    drug.getId(), drug.getDrugCode(), drug.getName(), drug.getBrandName(), drug.getGenericName(),
                    drug.getDescription(), drug.getDosageForm(), drug.getStrength(), drug.getRoute(),
                    drug.getTherapeuticCategory(), drug.getClassification().name(), drug.getStatus().name(),
                    drug.getApprovalNumber(), drug.getApprovalDate(), drug.getSafetyInformation(),
                    drug.getStorageConditions(), drug.getCatalogVersion(), drug.getCreatedBy(),
                    drug.getCreatedAt(), drug.getUpdatedAt(),
                    drug.getManufacturer() != null ? ManufacturerView.from(drug.getManufacturer()) : null,
                    drug.getActiveIngredients().stream().map(IngredientView::from).toList()
            );
        }
    }

    public record DrugRequest(
            @NotBlank @Size(max = 40) String drugCode,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 200) String brandName,
            @Size(max = 200) String genericName,
            String description,
            @Size(max = 80) String dosageForm,
            @Size(max = 80) String strength,
            @Size(max = 80) String route,
            @Size(max = 120) String therapeuticCategory,
            @NotNull DrugClassification classification,
            @NotNull DrugStatus status,
            @Size(max = 80) String approvalNumber,
            LocalDate approvalDate,
            String safetyInformation,
            String storageConditions,
            UUID manufacturerId,
            List<UUID> ingredientIds
    ) {
    }

    public record VersionView(
            UUID id,
            int versionNumber,
            String changeSummary,
            String changedBy,
            Instant createdAt,
            String snapshot
    ) {
        public static VersionView from(DrugVersion version) {
            return new VersionView(
                    version.getId(), version.getVersionNumber(), version.getChangeSummary(),
                    version.getChangedBy(), version.getCreatedAt(), version.getSnapshot()
            );
        }
    }

    public record DocumentView(
            UUID id,
            String fileName,
            String contentType,
            long sizeBytes,
            String sha256,
            String category,
            String description,
            String uploadedBy,
            Instant createdAt
    ) {
        public static DocumentView from(DrugDocument document) {
            return new DocumentView(
                    document.getId(), document.getFileName(), document.getContentType(), document.getSizeBytes(),
                    document.getSha256(), document.getCategory(), document.getDescription(),
                    document.getUploadedBy(), document.getCreatedAt()
            );
        }
    }
}
