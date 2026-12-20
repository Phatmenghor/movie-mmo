package com.movie.features.media.dto.response;

import lombok.Value;

@Value
public class StorageResponse {
    StorageMetrics metrics;
    long pendingCleanup;
}
