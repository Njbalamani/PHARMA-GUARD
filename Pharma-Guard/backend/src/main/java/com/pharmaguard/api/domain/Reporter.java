package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import com.pharmaguard.api.common.CryptoConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "reporters")
public class Reporter extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ReporterType reporterType = ReporterType.OTHER;

    @Column(length = 200)
    private String organization;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String email;

    @Convert(converter = CryptoConverter.class)
    @Column(columnDefinition = "text")
    private String phone;

    @Column(length = 80)
    private String country;

    @Column(nullable = false)
    private boolean consentToContact = false;
}
