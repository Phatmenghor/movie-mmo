package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class Genre {
    @NotBlank
    @Size(max = 80)
    String name;

    @Size(max = 80)
    String name_km;

    @Size(max = 2048)
    String image;
}
