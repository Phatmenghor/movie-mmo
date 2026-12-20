package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.NotNull;

public record AdsSettingsRequest(@NotNull Boolean enabled) {}
