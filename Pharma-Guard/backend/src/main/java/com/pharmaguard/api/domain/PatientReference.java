package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import com.pharmaguard.api.common.CryptoConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Privacy-by-design patient reference: no direct identifiers are stored.
 * Free-text clinical fields are encrypted at rest.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "patient_references", uniqueConstraints = @UniqueConstraint(name = "uk_patient_pseudonym", columnNames = "pseudonym_code"))
public class PatientReference extends BaseEntity {

    @Column(name = "pseudonym_code", nullable = false, length = 60)
    private String pseudonymCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AgeGroup ageGroup = AgeGroup.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Sex sex = Sex.UNKNOWN;

    private Double weightKg;

    @Column(length = 80)
    private String country;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String medicalHistory;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String concomitantMedications;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String notes;
}
