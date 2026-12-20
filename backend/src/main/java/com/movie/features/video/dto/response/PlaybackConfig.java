package com.movie.features.video.dto.response;

import lombok.Value;

@Value
public class PlaybackConfig {
    int readinessTimeoutMs;
    int maxRetries;
}
