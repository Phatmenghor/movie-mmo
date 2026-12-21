package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

@Value
public class EncodedImageVariants {
    EncodedImage primary;
    EncodedImage small;
    EncodedImage original;
}
