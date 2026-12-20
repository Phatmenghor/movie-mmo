package com.movie.features.auth.mapper;

import com.movie.features.auth.dto.response.RoleResponse;
import com.movie.features.auth.models.Role;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RoleMapper {
    @Mapping(target = "permissions", source = "permissions")
    RoleResponse toResponse(Role role, List<String> permissions);

    default Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }
}
