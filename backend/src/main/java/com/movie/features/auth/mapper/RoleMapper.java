package com.movie.features.auth.mapper;

import com.movie.features.auth.dto.request.RoleRequest;
import com.movie.features.auth.dto.response.RoleResponse;
import com.movie.features.auth.models.Role;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RoleMapper {
    RoleResponse toResponse(Role role);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "code", source = "code")
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "description", source = "request.description")
    @Mapping(target = "createdBy", source = "actor")
    @Mapping(target = "updatedBy", source = "actor")
    Role toEntity(RoleRequest request, String code, String actor);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "description", source = "request.description")
    @Mapping(target = "updatedBy", source = "actor")
    void updateEntity(RoleRequest request, String actor, @MappingTarget Role role);

    default Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC);
    }
}
