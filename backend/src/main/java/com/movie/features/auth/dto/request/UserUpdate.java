package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

import java.time.LocalDate;

@Value
public class UserUpdate {
    @Size(max = 120)
    String displayName;

    @Size(max = 50)
    String role;

    @Pattern(regexp = "ACTIVE|INACTIVE")
    String status;

    @Size(max = 500)
    String description;

    @Size(max = 30)
    String phoneNumber;

    @Past
    LocalDate birthDate;
}
