package com.movie.features.catalog.dto.response;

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
    String synopsis;
    int release_year;
    BigDecimal rating;
    Long genre_id;
    String genre;
    String genre_km;
    boolean featured;
    boolean trending;
    boolean published;
    String poster;
    String backdrop;
    String thumbnail;
    boolean needs_video_migration;
    long source_count;
    String title_km;
    String synopsis_km;
    String summary_en;
    String summary_km;
}
