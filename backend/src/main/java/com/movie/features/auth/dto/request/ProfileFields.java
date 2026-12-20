package com.movie.features.auth.dto.request;

import java.time.LocalDate;

public interface ProfileFields {
    String getDescription();

    String getJobTitle();

    String getLocation();

    String getPhoneNumber();

    String getWebsite();

    LocalDate getBirthDate();
}
