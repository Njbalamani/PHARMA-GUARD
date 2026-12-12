package com.pharmaguard.api.dto;

import java.time.Instant;
import java.util.UUID;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditView(
            UUID id,
            String username,
            String role,
            String action,
            String entityType,
            String entityId,
            String httpMethod,
            String path,
            String ipAddress,
            String details,
            Instant createdAt
    ) {
    }
}
