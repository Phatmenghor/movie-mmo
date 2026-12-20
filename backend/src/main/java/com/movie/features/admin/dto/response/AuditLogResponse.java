package com.movie.features.admin.dto.response;

import lombok.Value;

@Value
public class AuditLogResponse {
    java.util.UUID id;
    String actorEmail;
    String action;
    String entityType;
    String entityId;
    java.time.Instant createdAt;
}
