package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.beans.ConstructorProperties;
import java.time.LocalDate;

@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public final class UserCreate extends ProfileFields {
    @NotBlank
    @Email
    @Size(max = 254)
    private final String email;

    @NotBlank
    @Size(max = 120)
    private final String displayName;

    @NotBlank
    @Size(max = 72)
    @ToString.Exclude
    private final String password;

    @NotBlank
    @Size(max = 50)
    private final String role;

    @ConstructorProperties({
        "email", "displayName", "password", "role", "description", "jobTitle", "location",
        "phoneNumber", "website", "birthDate"
    })
    public UserCreate(
            String email, String displayName, String password, String role,
            String description, String jobTitle, String location, String phoneNumber,
            String website, LocalDate birthDate) {
        super(description, jobTitle, location, phoneNumber, website, birthDate);
        this.email = email;
        this.displayName = displayName;
        this.password = password;
        this.role = role;
    }
}
