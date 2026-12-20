package com.movie.features.video.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Value;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
@Value
public class SourceResponse {
    long id;
    long movie_id;
    long provider_id;
    String provider;
    String display_name;
    String source_url;
    String embed_url;
    String external_video_id;
    int priority;
    boolean enabled;
    String status;
    Integer duration_seconds;
    Instant last_checked_at;
    Instant last_success_at;
}
