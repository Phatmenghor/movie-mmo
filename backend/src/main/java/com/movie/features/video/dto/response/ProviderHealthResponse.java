package com.movie.features.video.dto.response;

import lombok.Value;

import java.time.Instant;

@Value
public class ProviderHealthResponse {
    long provider_id;
    String provider_code;
    boolean enabled;
    String health_status;
    long failure_count;
    String last_error_code;
    Instant last_checked_at;
    long sources;
    long broken_sources;
}
