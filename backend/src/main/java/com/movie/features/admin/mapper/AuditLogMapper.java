package com.movie.features.admin.mapper;

import com.movie.features.admin.dto.response.AuditLogResponse;
import com.movie.features.admin.models.AuditLog;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuditLogMapper {
    @Mapping(target = "actorEmail", source = "record", qualifiedByName = "actorLabel")
    AuditLogResponse toResponse(AuditLog record);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "actorId", source = "actorId")
    @Mapping(target = "action", source = "action")
    @Mapping(target = "entityType", source = "entityType")
    @Mapping(target = "entityId", source = "entityId")
    AuditLog toEntity(Long actorId, String action, String entityType, String entityId);

    @Named("actorLabel")
    default String actorLabel(AuditLog record) {
        return record.getActorId() == null ? "System" : "User #" + record.getActorId();
    }

    default Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }
}
