package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.beans.ConstructorProperties;
import java.time.LocalDate;

@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public final class UserUpdate extends ProfileFields {
    @Size(max = 120)
    private final String displayName;

    @Size(max = 50)
    private final String role;

    @Pattern(regexp = "ACTIVE|INACTIVE")
    private final String status;

    @ConstructorProperties({
        "displayName", "role", "status", "description", "jobTitle", "location", "phoneNumber",
        "website", "birthDate"
    })
    public UserUpdate(
            String displayName, String role, String status, String description,
            String jobTitle, String location, String phoneNumber, String website,
            LocalDate birthDate) {
        super(description, jobTitle, location, phoneNumber, website, birthDate);
        this.displayName = displayName;
        this.role = role;
        this.status = status;
    }
}
