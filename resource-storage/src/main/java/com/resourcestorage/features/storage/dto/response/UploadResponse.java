package com.resourcestorage.features.storage.dto.response;

import java.util.UUID;

public record UploadResponse(UUID id, String path, String project, String category, String storageMonth,
                             String smallUrl, String largeUrl, int width, int height, String contentType) {}
