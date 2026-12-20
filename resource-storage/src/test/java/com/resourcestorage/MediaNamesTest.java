package com.resourcestorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.resourcestorage.shared.constant.MediaNames;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

class MediaNamesTest {
    private static final UUID ID = UUID.fromString("abcdef12-3456-7890-abcd-ef1234567890");

    @Test
    void parsesModernPathWithProjectAndCategory() {
        assertEquals(new MediaNames.ModernPath("test-project", "Cover_1", ID),
                MediaNames.parseModernPath("/media/files/test-project/2026-12/Cover_1/" + ID));
    }

    @Test
    void parsesLegacyImageAndPhotoPaths() {
        assertEquals(new MediaNames.LegacyPath("Cover_1", ID),
                MediaNames.parseLegacyPath("/media/images/Cover_1/" + ID));
        for (String extension : new String[] {"png", "jpg", "webp"}) {
            assertEquals(new MediaNames.LegacyPath("general", ID),
                    MediaNames.parseLegacyPath("/media/photos/" + ID + "." + extension));
        }
        assertNull(MediaNames.parseLegacyPath("/media/photos/" + ID + ".jpeg"));
    }

    @Test
    void parsesLegacyMetadataFileNames() {
        assertEquals(ID, MediaNames.parseLegacyMetadataFile(ID + ".json"));
        assertNull(MediaNames.parseLegacyMetadataFile(ID + ".JSON"));
        assertNull(MediaNames.parseLegacyMetadataFile(ID + ".json.bak"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABCDEF12-3456-7890-ABCD-EF1234567890", "1-2-3-4-5", "invalid"})
    void rejectsNonCanonicalUuids(String value) {
        assertNull(MediaNames.parseModernPath("/media/files/test-project/2026-12/Cover_1/" + value));
        assertNull(MediaNames.parseLegacyPath("/media/images/Cover_1/" + value));
        assertNull(MediaNames.parseLegacyPath("/media/photos/" + value + ".png"));
        assertNull(MediaNames.parseLegacyMetadataFile(value + ".json"));
    }
}
