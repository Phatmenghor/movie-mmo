package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@EqualsAndHashCode
@ToString
@AllArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class ProfileFields {
    @Size(max = 500)
    private final String description;

    @Size(max = 120)
    private final String jobTitle;

    @Size(max = 120)
    private final String location;

    @Size(max = 30)
    private final String phoneNumber;

    @Size(max = 255)
    private final String website;

    @Past
    private final LocalDate birthDate;
}
