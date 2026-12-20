package com.movie.features.auth.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(UUID id, String email, String displayName, String role, String roleName,
                           List<String> permissions, boolean adminAccess, String status, boolean enabled,
                           boolean hasPassword, String authProvider, Instant lastLoginAt, Instant createdAt,
                           Instant updatedAt, String createdBy, String updatedBy, String description, String jobTitle,
                           String location, String phoneNumber, String website, String birthDate, String avatarUrl, String coverUrl) {}
