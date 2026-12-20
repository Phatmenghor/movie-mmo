package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import java.util.UUID;

@Value
public class UploadResponse {
    UUID id;
    String path;
    String project;
    String category;
    String storageMonth;
    String smallUrl;
    String largeUrl;
    int width;
    int height;
    String contentType;
}
