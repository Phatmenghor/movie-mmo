package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.features.storage.enums.Variant;
import jakarta.validation.constraints.Pattern;

public record ImageQuery(@Pattern(regexp = "small|large") String size) {
    public Variant variant() { return "small".equals(size) ? Variant.SMALL : Variant.LARGE; }
}
