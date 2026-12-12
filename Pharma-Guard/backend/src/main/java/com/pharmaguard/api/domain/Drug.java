package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "drugs", uniqueConstraints = @UniqueConstraint(name = "uk_drug_code", columnNames = "drug_code"))
public class Drug extends BaseEntity {

    @Column(name = "drug_code", nullable = false, length = 40)
    private String drugCode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 200)
    private String brandName;

    @Column(length = 200)
    private String genericName;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 80)
    private String dosageForm;

    @Column(length = 80)
    private String strength;

    @Column(length = 80)
    private String route;

    @Column(length = 120)
    private String therapeuticCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private DrugClassification classification = DrugClassification.PRESCRIPTION;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private DrugStatus status = DrugStatus.ACTIVE;

    @Column(length = 80)
    private String approvalNumber;

    private LocalDate approvalDate;

    @Column(columnDefinition = "text")
    private String safetyInformation;

    @Column(columnDefinition = "text")
    private String storageConditions;

    @Column(nullable = false)
    private int catalogVersion = 1;

    @Column(length = 80)
    private String createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manufacturer_id")
    private DrugManufacturer manufacturer;

    @ManyToMany
    @JoinTable(
            name = "drug_active_ingredients",
            joinColumns = @JoinColumn(name = "drug_id"),
            inverseJoinColumns = @JoinColumn(name = "ingredient_id")
    )
    private Set<ActiveIngredient> activeIngredients = new LinkedHashSet<>();
}
