package com.resourcestorage.features.storage.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AssetResponse(UUID id, String path, String project, String category, String filename,
                            String storageMonth, Instant modified, long bytes, Integer width, Integer height) {}
