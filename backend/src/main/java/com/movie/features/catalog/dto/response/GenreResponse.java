package com.movie.features.catalog.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Value;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@Value
public class GenreResponse {
    long id;
    UUID public_id;
    String name;
    String name_km;
    String image;
}
