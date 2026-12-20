package com.movie.features.video.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public final class VideoDtos {
    private VideoDtos() {}

    public record UploadRequest(@NotBlank @Pattern(regexp = "DAILYMOTION|PEERTUBE|RUMBLE") String provider,
                                @NotBlank @Size(max = 120) String title, boolean publicAccess, boolean forKids,
                                @NotNull MultipartFile file) {}
    public record UploadedVideo(String provider, String url) {}

    public record Parsed(String provider, String externalId, String embedUrl, String sourceUrl) {}
    public record ProviderUpdate(Boolean enabled, @Min(1) @Max(1000) Integer priority, @Size(max = 50) String display_name,
                                 Boolean manual_upload_enabled, @Size(max = 20) List<@NotBlank @Size(max = 300) String> allowed_origins) {}
    public record SourceInput(@NotBlank @Size(max = 20) String provider, @NotBlank @Size(max = 2048) String url,
                              @Size(max = 80) String display_name, @Min(1) @Max(1000) Integer priority, Boolean enabled) {}
    public record SourceUpdate(@Size(max = 80) String display_name, @Min(1) @Max(1000) Integer priority, Boolean enabled) {}
    public record Validate(@NotBlank @Size(max = 20) String provider, @NotBlank @Size(max = 2048) String url, Boolean check) {}
    public record PlaybackEvent(@NotNull @Positive Long movie_id, @Positive Long source_id,
                                @NotBlank @Pattern(regexp = "ready|playing|error|failover|unavailable") String event_type,
                                @Pattern(regexp = "[a-z_]{1,40}") String error_code) {}

    public record Capabilities(boolean url_validation, boolean official_embed, boolean manual_upload, boolean api_upload,
                               boolean remote_verification, String player_events, boolean seek_resume) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProviderResponse(long id, String provider_code, String display_name, boolean enabled, int priority,
                                   boolean manual_upload_enabled, boolean auto_upload_available, String connection_status,
                                   Instant last_verified_at, String health_status, long failure_count, String last_error_code,
                                   Instant last_checked_at, boolean account_configured, Long upload_quota, Integer config_keys,
                                   List<String> allowed_origins, Capabilities capabilities) {}
    public record ProviderHealthResponse(long provider_id, String provider_code, boolean enabled, String health_status,
                                         long failure_count, String last_error_code, Instant last_checked_at, long sources, long broken_sources) {}
    public record ProviderTestResponse(boolean ok, String code, ProviderResponse provider) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SourceResponse(long id, long movie_id, long provider_id, String provider, String display_name,
                                 String source_url, String embed_url, String external_video_id, int priority, boolean enabled,
                                 String status, Integer duration_seconds, Instant last_checked_at, Instant last_success_at) {}
    public record ValidationResponse(boolean valid, String provider, String external_video_id, String embed_url, String source_url,
                                     Boolean verified, String message, Integer duration_seconds, String title) {}
    public record SourceVerificationResponse(Boolean verified, String message, Integer duration_seconds, String title, SourceResponse source) {}
    public record PlaybackSource(long id, String provider, String display_name, String embed_url, String external_video_id,
                                 int priority, Integer duration_seconds, String health) {}
    public record PlaybackConfig(int readinessTimeoutMs, int maxRetries) {}
    public record PlaybackResponse(PlaybackConfig config, List<PlaybackSource> sources) {}
}
