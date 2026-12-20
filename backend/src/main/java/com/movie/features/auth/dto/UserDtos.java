package com.movie.features.auth.dto;

import com.movie.shared.dto.BaseFilterRequest;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.Data;
import lombok.EqualsAndHashCode;

public final class UserDtos {
    private UserDtos() {}

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class UserFilterRequest extends BaseFilterRequest {
        @Size(max = 50) private String role;
        @Pattern(regexp = "ACTIVE|INACTIVE") private String status;
        @Size(max = 20) private String authProvider;
    }

    public interface ProfileFields {
        String description();
        String jobTitle();
        String location();
        String phoneNumber();
        String website();
        LocalDate birthDate();
    }

    public record UserCreate(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 120) String displayName,
                             @NotBlank @Size(max = 72) String password, @NotBlank @Size(max = 50) String role,
                             @Size(max = 500) String description, @Size(max = 120) String jobTitle,
                             @Size(max = 120) String location, @Size(max = 30) String phoneNumber,
                             @Size(max = 255) String website, @Past LocalDate birthDate) implements ProfileFields {}

    public record UserUpdate(@Size(max = 120) String displayName, @Size(max = 50) String role,
                             @Pattern(regexp = "ACTIVE|INACTIVE") String status, @Size(max = 500) String description,
                             @Size(max = 120) String jobTitle, @Size(max = 120) String location, @Size(max = 30) String phoneNumber,
                             @Size(max = 255) String website, @Past LocalDate birthDate) implements ProfileFields {}

    public record ProfileUpdate(@Size(max = 120) String displayName, @Size(max = 150) String avatarUrl,
                                @Size(max = 150) String coverUrl, @Size(max = 500) String description,
                                @Size(max = 120) String jobTitle, @Size(max = 120) String location, @Size(max = 30) String phoneNumber,
                                @Size(max = 255) String website, @Past LocalDate birthDate) implements ProfileFields {}

    public record PasswordChange(@NotBlank @Size(max = 72) String currentPassword, @NotBlank @Size(max = 72) String newPassword) {}
    public record PasswordResetResponse(String defaultPassword) {}

    public record UserResponse(UUID id, String email, String displayName, String role, String roleName,
                               List<String> permissions, boolean adminAccess, String status, boolean enabled,
                               boolean hasPassword, String authProvider, Instant lastLoginAt, Instant createdAt,
                               Instant updatedAt, String createdBy, String updatedBy, String description, String jobTitle,
                               String location, String phoneNumber, String website, String birthDate, String avatarUrl, String coverUrl) {}
}
