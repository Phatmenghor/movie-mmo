package com.movie.features.media.dto;

import com.movie.shared.dto.BaseFilterRequest;
import java.time.Instant;
import java.util.Map;

public final class MediaDtos {
    private MediaDtos() {}

    public static final class AssetFilter extends BaseFilterRequest {}

    public record AssetResponse(String path, Instant modified, long bytes) {}
    public record CategoryMetrics(long bytes, long count) {}
    public record StorageMetrics(Map<String, CategoryMetrics> images, long totalImages, String encoding, long availableBytes, long totalBytes) {}
    public record StorageResponse(StorageMetrics metrics, long pendingCleanup) {}
}
