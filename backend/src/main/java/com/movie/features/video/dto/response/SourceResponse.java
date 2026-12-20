package com.movie.features.video.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SourceResponse(long id, long movie_id, long provider_id, String provider, String display_name,
                             String source_url, String embed_url, String external_video_id, int priority, boolean enabled,
                             String status, Integer duration_seconds, Instant last_checked_at, Instant last_success_at) {}
