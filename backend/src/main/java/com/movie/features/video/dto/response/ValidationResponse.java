package com.movie.features.video.dto.response;

public record ValidationResponse(boolean valid, String provider, String external_video_id, String embed_url, String source_url,
                                 Boolean verified, String message, Integer duration_seconds, String title) {}
