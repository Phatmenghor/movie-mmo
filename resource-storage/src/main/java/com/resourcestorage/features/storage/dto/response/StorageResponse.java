package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

@Value
public class StorageResponse {
    StorageMetrics metrics;
    long pendingCleanup;
}
