package com.movie.features.auth.dto.response;

import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
public class RoleResponse {
    UUID id;
    String code;
    String name;
    String description;
    long userCount;
    Instant createdAt;
    Instant updatedAt;
    String createdBy;
    String updatedBy;
}
