package com.movie.features.auth.dto;

import com.movie.shared.dto.BaseFilterRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.time.Instant;

public final class RoleDtos {
    private RoleDtos() {}

    public static class RoleFilterRequest extends BaseFilterRequest {

    }

    public record RoleResponse(UUID id, String code, String name, String description, long userCount,
                               List<String> permissions, Instant createdAt, Instant updatedAt, String createdBy, String updatedBy) {}

    public record RoleRequest(String code, @NotBlank @Size(max = 100) String name, @Size(max = 500) String description,
                              @Size(max = 40) Set<String> permissions) {}
}
