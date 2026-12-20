package com.movie.features.catalog.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Value;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@Value
public class AdResponse {
    long id;
    UUID public_id;
    String title;
    String title_km;
    String slot_id;
    String placement;
    String banner;
    String script_url;
    String target_url;
    boolean enabled;
    long impressions;
    long clicks;
}
