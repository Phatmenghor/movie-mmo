package com.movie.features.catalog.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GenreResponse(long id, UUID public_id, String name, String name_km, String image) {}
