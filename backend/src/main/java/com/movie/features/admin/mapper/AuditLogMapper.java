package com.movie.features.admin.mapper;

import com.movie.features.admin.dto.AuditDtos.AuditLogResponse;
import com.movie.features.admin.models.AuditLog;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {
    public AuditLogResponse toResponse(AuditLog record) {
        String actor = record.getActorId() == null ? "System" : "User #" + record.getActorId();
        return new AuditLogResponse(record.getId(), actor, record.getAction(), record.getEntityType(), record.getEntityId(),
                record.getCreatedAt().toInstant(java.time.ZoneOffset.UTC));
    }
}
