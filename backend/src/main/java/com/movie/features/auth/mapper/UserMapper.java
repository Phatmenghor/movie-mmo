package com.movie.features.auth.mapper;

import com.movie.features.auth.repository.AccountRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
    private final AccountRepository repository;
    private final ObjectMapper mapper;

    public UserMapper(AccountRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public Map<String, Object> toResponse(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            result.putAll(mapper.readValue(row.get("profile").toString(), new TypeReference<Map<String, Object>>() {}));
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Cannot read profile", exception);
        }
        String email = (String) row.get("email");
        String role = (String) row.get("role");
        var permissions = repository.permissions(role);
        result.put("id", row.get("public_id").toString());
        result.put("email", email);
        result.put("displayName", row.get("display_name") == null ? email.substring(0, email.indexOf('@')) : row.get("display_name"));
        result.put("role", role);
        result.put("roleName", row.get("role_name"));
        result.put("permissions", permissions);
        result.put("adminAccess", !permissions.isEmpty());
        result.put("status", Boolean.TRUE.equals(row.get("enabled")) ? "ACTIVE" : "INACTIVE");
        result.put("enabled", row.get("enabled"));
        result.put("hasPassword", true);
        result.put("authProvider", "LOCAL");
        result.put("lastLoginAt", row.get("last_login_at"));
        result.put("createdAt", row.get("created_at"));
        result.put("updatedAt", row.get("updated_at"));
        result.put("createdBy", row.get("created_by"));
        result.put("updatedBy", row.get("updated_by"));
        return result;
    }
}
