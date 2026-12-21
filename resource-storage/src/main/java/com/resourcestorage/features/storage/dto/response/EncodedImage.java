package com.resourcestorage.features.storage.dto.response;

import lombok.ToString;
import lombok.Value;

@Value
@ToString(onlyExplicitlyIncluded = true)
public class EncodedImage {
    byte[] bytes;
    @ToString.Include int width;
    @ToString.Include int height;
    @ToString.Include String contentType;
}
