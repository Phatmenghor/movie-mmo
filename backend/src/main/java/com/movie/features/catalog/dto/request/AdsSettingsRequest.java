package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.NotNull;

import lombok.Value;

@Value
public class AdsSettingsRequest {
    @NotNull Boolean enabled;
}
