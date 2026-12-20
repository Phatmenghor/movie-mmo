package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import org.springframework.core.io.Resource;

@Value
public class StoredImageResponse {
    String contentType;
    long length;
    String etag;
    Resource resource;
}
