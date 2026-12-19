package com.movie.features.auth.mapper;

import com.movie.features.auth.dto.RoleDtos.RoleResponse;
import com.movie.features.auth.models.Role;
import com.movie.features.auth.repository.AccountRepository;
import java.time.ZoneOffset;
import org.springframework.stereotype.Component;

@Component
public class RoleMapper {
    private final AccountRepository accounts;

    public RoleMapper(AccountRepository accounts) { this.accounts = accounts; }

    public RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getId(), role.getCode(), role.getName(), role.getDescription(),
                role.getUserCount(), accounts.permissions(role.getCode()), role.getCreatedAt().toInstant(ZoneOffset.UTC),
                role.getUpdatedAt() == null ? null : role.getUpdatedAt().toInstant(ZoneOffset.UTC),
                role.getCreatedBy(), role.getUpdatedBy());
    }
}
