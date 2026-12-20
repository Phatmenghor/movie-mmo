package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import lombok.Value;

import java.math.BigDecimal;

@Value
public class Movie {
    @NotBlank
    @Size(max = 200)
    String title;

    @NotBlank
    @Size(max = 12000)
    String synopsis;

    @NotNull
    @Min(1888)
    @Max(2200)
    Integer release_year;

    @NotNull
    @DecimalMin("0")
    @DecimalMax("10")
    BigDecimal rating;

    @Positive Long genre_id;
    boolean featured;
    boolean trending;
    boolean published;

    @Size(max = 2048)
    String poster;

    @Size(max = 2048)
    String backdrop;

    @Size(max = 2048)
    String thumbnail;

    @Size(max = 200)
    String title_km;

    @Size(max = 12000)
    String synopsis_km;

    @Size(max = 1000)
    String summary_en;

    @Size(max = 1000)
    String summary_km;
}
