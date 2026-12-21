package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import org.springframework.core.io.Resource;

import java.util.UUID;

@Value
public class StoredImageResponse {
    String contentType;
    long length;
    UUID assetId;
    Resource resource;
}
