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
@Table(name = "active_ingredients", uniqueConstraints = @UniqueConstraint(name = "uk_ingredient_name", columnNames = "name"))
public class ActiveIngredient extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 40)
    private String casNumber;

    @Column(columnDefinition = "text")
    private String description;

    @Column(length = 120)
    private String typicalStrength;

    @Column(nullable = false)
    private boolean controlledSubstance = false;

    @Column(columnDefinition = "text")
    private String notes;
}
