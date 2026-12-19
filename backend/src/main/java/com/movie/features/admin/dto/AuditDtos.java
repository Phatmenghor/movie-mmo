package com.movie.features.admin.dto;

import com.movie.shared.dto.BaseFilterRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

public final class AuditDtos {
    private AuditDtos() {}

    public record AuditLogResponse(java.util.UUID id, String actorEmail, String action, String entityType,
                                   String entityId, java.time.Instant createdAt) {}

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class AuditFilterRequest extends BaseFilterRequest {
        private String action;
        private String entityType;
    }
}
