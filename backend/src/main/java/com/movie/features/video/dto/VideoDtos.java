package com.movie.features.video.dto;

import java.math.BigDecimal;
import java.util.List;

public final class VideoDtos {
    private VideoDtos() {}

    public record UploadedVideo(String provider, String url) {}

    public record Parsed(String provider, String externalId, String embedUrl, String sourceUrl) {}
    public record ProviderUpdate(Boolean enabled, Integer priority, String display_name, Boolean manual_upload_enabled,
                          List<String> allowed_origins) {}
    public record SourceInput(String provider, String url, String display_name, Integer priority, Boolean enabled) {}
    public record Validate(String provider, String url, Boolean check) {}
    public record PlaybackEvent(Long movie_id, Long source_id, String event_type, String error_code) {}
}
