package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import lombok.ToString;
import lombok.Value;

import java.time.LocalDate;

@Value
public class UserCreate {
    @NotBlank
    @Email
    @Size(max = 254)
    String email;

    @NotBlank
    @Size(max = 120)
    String displayName;

    @NotBlank
    @Size(max = 72)
    @ToString.Exclude
    String password;

    @NotBlank
    @Size(max = 50)
    String role;

    @Size(max = 500)
    String description;

    @Size(max = 30)
    String phoneNumber;

    @Past
    LocalDate birthDate;
}
