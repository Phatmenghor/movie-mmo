package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import java.util.Map;

@Value
public class StorageMetrics {
    Map<String, CategoryMetrics> images;
    long totalImages;
    String encoding;
    long availableBytes;
    long totalBytes;
}
