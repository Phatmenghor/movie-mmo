package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Size;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.beans.ConstructorProperties;
import java.time.LocalDate;

@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public final class ProfileUpdate extends ProfileFields {
    @Size(max = 120)
    private final String displayName;

    @Size(max = 150)
    private final String avatarUrl;

    @Size(max = 150)
    private final String coverUrl;

    @ConstructorProperties({
        "displayName", "avatarUrl", "coverUrl", "description", "jobTitle", "location",
        "phoneNumber", "website", "birthDate"
    })
    public ProfileUpdate(
            String displayName, String avatarUrl, String coverUrl, String description,
            String jobTitle, String location, String phoneNumber, String website,
            LocalDate birthDate) {
        super(description, jobTitle, location, phoneNumber, website, birthDate);
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
        this.coverUrl = coverUrl;
    }
}
