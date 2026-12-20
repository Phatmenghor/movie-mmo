package com.movie.features.masterdata.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Value;

import java.math.BigDecimal;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@Value
public class MovieResponse {
    long id;
    UUID public_id;
    String title;
    BigDecimal rating;
    Long category_id;
    String category;
    String category_km;
    Long movie_type_id;
    String movie_type;
    String movie_type_km;
    Long group_id;
    String group;
    String group_km;
}
