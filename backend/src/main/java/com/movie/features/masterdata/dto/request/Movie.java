package com.movie.features.masterdata.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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

    @NotNull
    @DecimalMin("0")
    @DecimalMax("10")
    BigDecimal rating;

    @Positive Long category_id;
    @Positive Long movie_type_id;
    @Positive Long group_id;
}
