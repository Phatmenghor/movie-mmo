package com.movie.features.auth.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.auth.dto.response.UserResponse;
import com.movie.features.auth.constant.StaffRoles;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class UserResponseAssembler {
    private static final List<String> PROFILE_FIELDS =
            List.of(
                    "description",
                    "jobTitle",
                    "location",
                    "phoneNumber",
                    "website",
                    "birthDate",
                    "avatarUrl",
                    "coverUrl");

    private final ObjectMapper json;
    private final UserMapper mapper;

    public UserResponse toResponse(Map<String, Object> row) {
        var values = new LinkedHashMap<>(row);
        boolean enabled = Boolean.TRUE.equals(row.get("enabled"));
        String email = (String) row.get("email");

        values.put(
                "displayName",
                row.get("display_name") == null ? email.split("@", 2)[0] : row.get("display_name"));
        values.put("adminAccess", enabled && StaffRoles.isStaff((String) row.get("role")));
        values.put("status", enabled ? "ACTIVE" : "INACTIVE");
        values.put("enabled", enabled);
        try {
            var profile = json.readTree(row.get("profile").toString());
            for (String field : PROFILE_FIELDS) values.put(field, profile.path(field).asText(null));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read profile", exception);
        }
        return mapper.toResponse(values);
    }
}
