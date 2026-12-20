package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.features.storage.enums.Variant;

import lombok.Value;

@Value
public class ImageReadRequest {
    String path;
    Variant variant;
}
