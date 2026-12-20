package com.resourcestorage.global.constant;

import java.util.Set;

public final class MediaNames {
    public static final String PROJECT_CODE = "[a-z][a-z0-9-]{0,31}";
    public static final String CATEGORY = "[A-Za-z0-9][A-Za-z0-9_-]{0,31}";
    public static final String UUID =
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    private static final Set<String> RESERVED_DIRECTORIES =
            Set.of("images", "metadata", "photos", "videos");

    public static boolean reservedProjectCode(String code) {
        return RESERVED_DIRECTORIES.contains(code);
    }

    private MediaNames() {}
}
