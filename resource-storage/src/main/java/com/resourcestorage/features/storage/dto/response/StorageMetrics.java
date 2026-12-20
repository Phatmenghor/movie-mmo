package com.resourcestorage.features.storage.dto.response;

import java.util.Map;

public record StorageMetrics(Map<String, CategoryMetrics> images, long totalImages, String encoding, long availableBytes, long totalBytes) {}
