package com.movie.features.auth.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoleResponse(UUID id, String code, String name, String description, long userCount,
                           List<String> permissions, Instant createdAt, Instant updatedAt, String createdBy, String updatedBy) {}
