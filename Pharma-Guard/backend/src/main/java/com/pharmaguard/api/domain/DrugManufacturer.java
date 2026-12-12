package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "drug_manufacturers", uniqueConstraints = @UniqueConstraint(name = "uk_manufacturer_name", columnNames = "name"))
public class DrugManufacturer extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 80)
    private String country;

    @Column(columnDefinition = "text")
    private String address;

    @Column(length = 160)
    private String contactEmail;

    @Column(length = 40)
    private String contactPhone;

    @Column(length = 80)
    private String licenseNumber;

    @Column(length = 200)
    private String website;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(nullable = false)
    private boolean active = true;
}
