package com.movie.features.video.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProviderResponse(long id, String provider_code, String display_name, boolean enabled, int priority,
                               boolean manual_upload_enabled, boolean auto_upload_available, String connection_status,
                               Instant last_verified_at, String health_status, long failure_count, String last_error_code,
                               Instant last_checked_at, boolean account_configured, Long upload_quota, Integer config_keys,
                               List<String> allowed_origins, Capabilities capabilities) {}
