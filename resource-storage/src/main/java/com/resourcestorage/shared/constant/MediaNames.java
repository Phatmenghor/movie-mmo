package com.resourcestorage.shared.constant;

import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public final class MediaNames {
    public static final String PROJECT_CODE = "[a-z][a-z0-9-]{0,31}";
    private static final Pattern MODERN_PATH =
            Pattern.compile("/media/(" + PROJECT_CODE + ")/\\d{4}-\\d{2}/([^/]+)");

    private static final Set<String> RESERVED_DIRECTORIES =
            Set.of("images", "metadata", "photos", "videos");

    public static boolean reservedProjectCode(String code) {
        return RESERVED_DIRECTORIES.contains(code);
    }

    public static ModernPath parseModernPath(String path) {
        var match = MODERN_PATH.matcher(path);
        if (!match.matches()) return null;
        UUID id = parseCanonicalUuid(match.group(2));
        return id == null ? null : new ModernPath(match.group(1), id);
    }

    private static UUID parseCanonicalUuid(String value) {
        try {
            UUID id = UUID.fromString(value);
            return id.toString().equals(value) ? id : null;
        } catch (IllegalArgumentException error) {
            return null;
        }
    }

    public record ModernPath(String project, UUID id) {}

    private MediaNames() {}
}
