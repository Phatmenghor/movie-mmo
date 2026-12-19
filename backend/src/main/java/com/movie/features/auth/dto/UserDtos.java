package com.movie.features.auth.dto;

import com.movie.shared.dto.BaseFilterRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

public final class UserDtos {
    private UserDtos() {}

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class UserFilterRequest extends BaseFilterRequest {
        private String role;
        private String status;
        private String authProvider;


    }

    public record UserCreate(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 120) String displayName,
                             @NotBlank String password, @NotBlank String role, String description, String jobTitle,
                             String location, String phoneNumber, String website, String birthDate) {}
    public record LegacyUser(String email, String password, String role, Boolean enabled) {}
    public record PasswordChange(@NotBlank String currentPassword, @NotBlank String newPassword) {}
}
