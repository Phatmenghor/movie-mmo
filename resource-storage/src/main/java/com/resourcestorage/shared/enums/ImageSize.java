package com.resourcestorage.shared.enums;

import java.util.Locale;

public enum ImageSize {
    SMALL,
    MEDIUM,
    ORIGINAL;

    public String queryValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
