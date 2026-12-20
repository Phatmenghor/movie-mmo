package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.ToString;
import lombok.Value;

@Value
public class PasswordChange {
    @NotBlank
    @Size(max = 72)
    @ToString.Exclude
    String currentPassword;

    @NotBlank
    @Size(max = 72)
    @ToString.Exclude
    String newPassword;
}
