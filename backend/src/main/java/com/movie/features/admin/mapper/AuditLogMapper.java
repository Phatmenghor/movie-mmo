package com.movie.features.admin.mapper;

import com.movie.features.admin.dto.response.AuditLogResponse;
import com.movie.features.admin.models.AuditLog;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuditLogMapper {
    @Mapping(target = "actorEmail", source = "record", qualifiedByName = "actorLabel")
    AuditLogResponse toResponse(AuditLog record);

    @Named("actorLabel")
    default String actorLabel(AuditLog record) {
        return record.getActorId() == null ? "System" : "User #" + record.getActorId();
    }

    default Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }
}
