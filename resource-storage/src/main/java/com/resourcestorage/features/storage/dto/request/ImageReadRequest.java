package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.shared.enums.ImageSize;

import lombok.Value;

@Value
public class ImageReadRequest {
    String path;
    ImageSize size;
}
