package com.resourcestorage.shared.constant;

import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public final class MediaNames {
    public static final String PROJECT_CODE = "[a-z][a-z0-9-]{0,31}";
    public static final String CATEGORY = "[A-Za-z0-9][A-Za-z0-9_-]{0,31}";
    private static final Pattern LEGACY_PATH =
            Pattern.compile(
                    "/media/(?:images/(" + CATEGORY + ")/([^/]+)|photos/([^/.]+)\\.(?:png|jpg|webp))");
    private static final Pattern MODERN_PATH =
            Pattern.compile(
                    "/media/files/(" + PROJECT_CODE + ")/\\d{4}-\\d{2}/(" + CATEGORY + ")/([^/]+)");
    private static final Pattern LEGACY_METADATA_FILE = Pattern.compile("([^.]+)\\.json");

    private static final Set<String> RESERVED_DIRECTORIES =
            Set.of("images", "metadata", "photos", "videos");

    public static boolean reservedProjectCode(String code) {
        return RESERVED_DIRECTORIES.contains(code);
    }

    public static ModernPath parseModernPath(String path) {
        var match = MODERN_PATH.matcher(path);
        if (!match.matches()) return null;
        UUID id = parseCanonicalUuid(match.group(3));
        return id == null ? null : new ModernPath(match.group(1), match.group(2), id);
    }

    public static LegacyPath parseLegacyPath(String path) {
        var match = LEGACY_PATH.matcher(path);
        if (!match.matches()) return null;
        String category = match.group(1);
        UUID id = parseCanonicalUuid(category == null ? match.group(3) : match.group(2));
        return id == null ? null : new LegacyPath(category == null ? "general" : category, id);
    }

    public static UUID parseLegacyMetadataFile(String name) {
        var match = LEGACY_METADATA_FILE.matcher(name);
        return match.matches() ? parseCanonicalUuid(match.group(1)) : null;
    }

    private static UUID parseCanonicalUuid(String value) {
        try {
            UUID id = UUID.fromString(value);
            return id.toString().equals(value) ? id : null;
        } catch (IllegalArgumentException error) {
            return null;
        }
    }

    public record ModernPath(String project, String category, UUID id) {}

    public record LegacyPath(String category, UUID id) {}

    private MediaNames() {}
}
