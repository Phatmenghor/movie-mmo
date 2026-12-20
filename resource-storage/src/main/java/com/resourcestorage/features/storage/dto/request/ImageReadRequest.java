package com.resourcestorage.features.storage.dto.request;

import lombok.Value;

@Value
public class ImageReadRequest {
    String path;
    String size;
}
