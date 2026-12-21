package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.shared.enums.ImageSize;

import jakarta.validation.constraints.Pattern;

import lombok.Value;


@Value
public class ImageQuery {
    @Pattern(regexp = "small|sm|medium|md|large|original")
    String size;

    public ImageSize requestedSize() {
        return switch (size) {
            case "small", "sm" -> ImageSize.SMALL;
            case "original" -> ImageSize.ORIGINAL;
            case null, default -> ImageSize.MEDIUM;
        };
    }
}
