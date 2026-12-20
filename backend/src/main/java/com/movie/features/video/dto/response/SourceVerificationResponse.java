package com.movie.features.video.dto.response;

public record SourceVerificationResponse(Boolean verified, String message, Integer duration_seconds, String title, SourceResponse source) {}
