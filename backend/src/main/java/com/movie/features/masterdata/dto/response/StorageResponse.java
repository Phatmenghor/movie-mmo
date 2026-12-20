package com.movie.features.masterdata.dto.response;

import lombok.Value;

@Value
public class StorageResponse {
    StorageMetrics metrics;
    long pendingCleanup;
}
