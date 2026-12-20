package com.resourcestorage.features.storage.dto.request;

import jakarta.validation.constraints.Pattern;

import lombok.Value;

@Value
public class ImageQuery {
    @Pattern(regexp = "small|large")
    String size;
}
