package com.movie.features.video.dto.response;

public record PlaybackConfig(int readinessTimeoutMs, int maxRetries) {}
