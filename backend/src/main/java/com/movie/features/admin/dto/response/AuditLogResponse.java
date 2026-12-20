package com.movie.features.admin.dto.response;

public record AuditLogResponse(java.util.UUID id, String actorEmail, String action, String entityType,
                               String entityId, java.time.Instant createdAt) {}
