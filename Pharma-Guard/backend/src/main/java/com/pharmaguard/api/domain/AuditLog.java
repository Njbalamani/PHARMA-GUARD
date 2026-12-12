package com.pharmaguard.api.domain;

import com.pharmaguard.api.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_username", columnList = "username"),
        @Index(name = "idx_audit_created", columnList = "created_at")
})
public class AuditLog extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String username;

    @Column(length = 40)
    private String role;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(length = 80)
    private String entityType;

    @Column(length = 80)
    private String entityId;

    @Column(length = 10)
    private String httpMethod;

    @Column(length = 400)
    private String path;

    @Column(length = 60)
    private String ipAddress;

    @Column(columnDefinition = "text")
    private String details;
}
