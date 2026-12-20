package com.resourcestorage.features.storage.dto.response;

public record StorageResponse(StorageMetrics metrics, long pendingCleanup) {}
