package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import lombok.Value;

import java.time.LocalDate;

@Value
public class ProfileUpdate {
    @Size(max = 120)
    String displayName;

    @Size(max = 150)
    String avatarUrl;

    @Size(max = 150)
    String coverUrl;

    @Size(max = 500)
    String description;

    @Size(max = 30)
    String phoneNumber;

    @Past
    LocalDate birthDate;
}
