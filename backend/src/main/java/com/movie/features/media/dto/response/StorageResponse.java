package com.movie.features.media.dto.response;

public record StorageResponse(StorageMetrics metrics, long pendingCleanup) {}
