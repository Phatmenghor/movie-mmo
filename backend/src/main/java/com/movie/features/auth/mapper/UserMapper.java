package com.movie.features.auth.mapper;

import com.movie.features.auth.dto.response.UserResponse;
import com.movie.shared.mapper.SqlValueMapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.Map;

@Mapper(
        componentModel = "spring",
        uses = SqlValueMapper.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    @Mapping(target = "id", source = "public_id")
    @Mapping(target = "roleName", source = "role_name")
    @Mapping(target = "lastLoginAt", source = "last_login_at")
    @Mapping(target = "createdAt", source = "created_at")
    @Mapping(target = "updatedAt", source = "updated_at")
    @Mapping(target = "createdBy", source = "created_by")
    @Mapping(target = "updatedBy", source = "updated_by")
    @Mapping(target = "hasPassword", constant = "true")
    @Mapping(target = "authProvider", constant = "LOCAL")
    UserResponse toResponse(Map<String, Object> row);
}
