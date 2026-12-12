package com.pharmaguard.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.common.NotFoundException;
import com.pharmaguard.api.domain.ActiveIngredient;
import com.pharmaguard.api.domain.Drug;
import com.pharmaguard.api.domain.DrugManufacturer;
import com.pharmaguard.api.domain.DrugStatus;
import com.pharmaguard.api.domain.DrugVersion;
import com.pharmaguard.api.dto.DrugDtos;
import com.pharmaguard.api.repo.ActiveIngredientRepository;
import com.pharmaguard.api.repo.DrugManufacturerRepository;
import com.pharmaguard.api.repo.DrugRepository;
import com.pharmaguard.api.repo.DrugVersionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DrugService {

    private final DrugRepository drugRepository;
    private final DrugManufacturerRepository manufacturerRepository;
    private final ActiveIngredientRepository ingredientRepository;
    private final DrugVersionRepository versionRepository;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<DrugDtos.DrugSummary> search(String q, DrugStatus status, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return drugRepository.search(query, status, pageable).map(DrugDtos.DrugSummary::from);
    }

    @Transactional(readOnly = true)
    public List<DrugDtos.DrugSummary> options() {
        return drugRepository.findAll(Sort.by("name")).stream().map(DrugDtos.DrugSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public DrugDtos.DrugDetail get(UUID id) {
        return DrugDtos.DrugDetail.from(requireDrug(id));
    }

    @Transactional
    public DrugDtos.DrugDetail create(DrugDtos.DrugRequest request, String actor) {
        if (drugRepository.existsByDrugCodeIgnoreCase(request.drugCode())) {
            throw new BusinessRuleException("Drug code already exists");
        }
        Drug drug = new Drug();
        apply(drug, request);
        drug.setCreatedBy(actor);
        drug.setCatalogVersion(1);
        Drug saved = drugRepository.save(drug);
        writeVersion(saved, "Initial catalog record", actor);
        auditService.record("DRUG_CREATED", "Drug", saved.getId().toString(),
                "Created drug " + saved.getName() + " (" + saved.getDrugCode() + ")");
        return DrugDtos.DrugDetail.from(saved);
    }

    @Transactional
    public DrugDtos.DrugDetail update(UUID id, DrugDtos.DrugRequest request, String actor, String changeSummary) {
        Drug drug = requireDrug(id);
        drugRepository.findByDrugCodeIgnoreCase(request.drugCode())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BusinessRuleException("Drug code is already used by another product");
                });
        apply(drug, request);
        drug.setCatalogVersion(drug.getCatalogVersion() + 1);
        Drug saved = drugRepository.save(drug);
        writeVersion(saved, changeSummary == null || changeSummary.isBlank()
                ? "Catalog record updated" : changeSummary.trim(), actor);
        auditService.record("DRUG_UPDATED", "Drug", saved.getId().toString(),
                "Updated drug " + saved.getName() + " to catalog version " + saved.getCatalogVersion());
        return DrugDtos.DrugDetail.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DrugDtos.VersionView> versions(UUID drugId) {
        requireDrug(drugId);
        return versionRepository.findByDrugIdOrderByVersionNumberDesc(drugId).stream()
                .map(DrugDtos.VersionView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Drug requireDrug(UUID id) {
        return drugRepository.findById(id).orElseThrow(() -> new NotFoundException("Drug not found"));
    }

    @Transactional(readOnly = true)
    public List<DrugDtos.ManufacturerView> manufacturers() {
        return manufacturerRepository.findAllByOrderByNameAsc().stream()
                .map(DrugDtos.ManufacturerView::from)
                .toList();
    }

    @Transactional
    public DrugDtos.ManufacturerView createManufacturer(DrugDtos.ManufacturerRequest request) {
        if (manufacturerRepository.existsByNameIgnoreCase(request.name())) {
            throw new BusinessRuleException("Manufacturer name already exists");
        }
        DrugManufacturer manufacturer = new DrugManufacturer();
        manufacturer.setName(request.name().trim());
        manufacturer.setCountry(request.country());
        manufacturer.setAddress(request.address());
        manufacturer.setContactEmail(request.contactEmail());
        manufacturer.setContactPhone(request.contactPhone());
        manufacturer.setLicenseNumber(request.licenseNumber());
        manufacturer.setWebsite(request.website());
        manufacturer.setNotes(request.notes());
        manufacturer.setActive(request.active());
        DrugManufacturer saved = manufacturerRepository.save(manufacturer);
        auditService.record("MANUFACTURER_CREATED", "DrugManufacturer", saved.getId().toString(),
                "Created manufacturer " + saved.getName());
        return DrugDtos.ManufacturerView.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DrugDtos.IngredientView> ingredients() {
        return ingredientRepository.findAllByOrderByNameAsc().stream()
                .map(DrugDtos.IngredientView::from)
                .toList();
    }

    @Transactional
    public DrugDtos.IngredientView createIngredient(DrugDtos.IngredientRequest request) {
        if (ingredientRepository.existsByNameIgnoreCase(request.name())) {
            throw new BusinessRuleException("Ingredient name already exists");
        }
        ActiveIngredient ingredient = new ActiveIngredient();
        ingredient.setName(request.name().trim());
        ingredient.setCasNumber(request.casNumber());
        ingredient.setTypicalStrength(request.typicalStrength());
        ingredient.setControlledSubstance(request.controlledSubstance());
        ingredient.setDescription(request.description());
        ActiveIngredient saved = ingredientRepository.save(ingredient);
        auditService.record("INGREDIENT_CREATED", "ActiveIngredient", saved.getId().toString(),
                "Created active ingredient " + saved.getName());
        return DrugDtos.IngredientView.from(saved);
    }

    private void apply(Drug drug, DrugDtos.DrugRequest request) {
        drug.setDrugCode(request.drugCode().trim());
        drug.setName(request.name().trim());
        drug.setBrandName(request.brandName());
        drug.setGenericName(request.genericName());
        drug.setDescription(request.description());
        drug.setDosageForm(request.dosageForm());
        drug.setStrength(request.strength());
        drug.setRoute(request.route());
        drug.setTherapeuticCategory(request.therapeuticCategory());
        drug.setClassification(request.classification());
        drug.setStatus(request.status());
        drug.setApprovalNumber(request.approvalNumber());
        drug.setApprovalDate(request.approvalDate());
        drug.setSafetyInformation(request.safetyInformation());
        drug.setStorageConditions(request.storageConditions());
        if (request.manufacturerId() != null) {
            manufacturerRepository.findById(request.manufacturerId())
                    .orElseThrow(() -> new NotFoundException("Manufacturer not found"));
        }
        drug.setManufacturer(request.manufacturerId() == null ? null
                : manufacturerRepository.getReferenceById(request.manufacturerId()));
        LinkedHashSet<ActiveIngredient> ingredients = new LinkedHashSet<>();
        if (request.ingredientIds() != null) {
            for (UUID ingredientId : request.ingredientIds()) {
                ingredients.add(ingredientRepository.findById(ingredientId)
                        .orElseThrow(() -> new NotFoundException("Active ingredient not found: " + ingredientId)));
            }
        }
        drug.setActiveIngredients(ingredients);
    }

    private void writeVersion(Drug drug, String summary, String actor) {
        DrugVersion version = new DrugVersion();
        version.setDrug(drug);
        version.setVersionNumber(drug.getCatalogVersion());
        version.setChangeSummary(summary);
        version.setChangedBy(actor);
        try {
            version.setSnapshot(objectMapper.writeValueAsString(DrugDtos.DrugDetail.from(drug)));
        } catch (JsonProcessingException ex) {
            version.setSnapshot("{\"error\":\"snapshot serialization failed\"}");
        }
        versionRepository.save(version);
    }
}
