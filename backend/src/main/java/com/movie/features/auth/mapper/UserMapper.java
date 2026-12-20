package com.movie.features.auth.mapper;

import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.auth.dto.response.UserResponse;
import com.movie.features.auth.repository.AccountRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {
    private final AccountRepository repository;
    private final ObjectMapper mapper;

    public UserResponse toResponse(Map<String, Object> row) {
        JsonNode profile;
        try {
            profile = mapper.readTree(row.get("profile").toString());
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Cannot read profile", exception);
        }
        String email = (String) row.get("email");
        String name = (String) row.get("display_name");
        String role = (String) row.get("role");
        var permissions = repository.permissions(role);
        boolean enabled = Boolean.TRUE.equals(row.get("enabled"));
        return new UserResponse((UUID) row.get("public_id"), email, name == null ? email.split("@", 2)[0] : name,
                role, (String) row.get("role_name"), permissions, !permissions.isEmpty(), enabled ? "ACTIVE" : "INACTIVE", enabled,
                true, "LOCAL", timestamp(row, "last_login_at"), timestamp(row, "created_at"), timestamp(row, "updated_at"),
                (String) row.get("created_by"), (String) row.get("updated_by"),
                text(profile, "description"), text(profile, "jobTitle"), text(profile, "location"), text(profile, "phoneNumber"),
                text(profile, "website"), text(profile, "birthDate"), text(profile, "avatarUrl"), text(profile, "coverUrl"));
    }

    private static Instant timestamp(Map<String, Object> row, String field) {
        return switch (row.get(field)) {
            case Timestamp timestamp -> timestamp.toInstant();
            case Instant instant -> instant;
            case java.time.OffsetDateTime offset -> offset.toInstant();
            case null, default -> null;
        };
    }

    private static String text(JsonNode profile, String field) { return profile.path(field).asText(null); }
}
