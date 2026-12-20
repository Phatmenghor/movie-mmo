package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Genre(@NotBlank @Size(max = 80) String name, @Size(max = 80) String name_km, @Size(max = 2048) String image) {}
