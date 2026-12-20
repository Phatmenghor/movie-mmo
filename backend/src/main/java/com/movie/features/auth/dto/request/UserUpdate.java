package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

import java.time.LocalDate;

@Value
public class UserUpdate implements ProfileFields {
    @Size(max = 120)
    String displayName;

    @Size(max = 50)
    String role;

    @Pattern(regexp = "ACTIVE|INACTIVE")
    String status;

    @Size(max = 500)
    String description;

    @Size(max = 120)
    String jobTitle;

    @Size(max = 120)
    String location;

    @Size(max = 30)
    String phoneNumber;

    @Size(max = 255)
    String website;

    @Past LocalDate birthDate;
}
