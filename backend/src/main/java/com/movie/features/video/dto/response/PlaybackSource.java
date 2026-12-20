package com.movie.features.video.dto.response;

public record PlaybackSource(long id, String provider, String display_name, String embed_url, String external_video_id,
                             int priority, Integer duration_seconds, String health) {}
