package com.movie.features.auth.dto.request;

import java.time.LocalDate;

public interface ProfileFields {
    String description();
    String jobTitle();
    String location();
    String phoneNumber();
    String website();
    LocalDate birthDate();
}
