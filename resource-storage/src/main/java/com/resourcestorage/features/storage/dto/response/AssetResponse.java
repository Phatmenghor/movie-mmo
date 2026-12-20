package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
public class AssetResponse {
    UUID id;
    String path;
    String project;
    String category;
    String filename;
    String storageMonth;
    Instant createdAt;
    Instant modified;
    long bytes;
    Integer width;
    Integer height;
}
