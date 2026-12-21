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
    void parsesModernPathWithProject() {
        assertEquals(
                new MediaNames.ModernPath("test-project", ID),
                MediaNames.parseModernPath("/media/test-project/2026-12/" + ID));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABCDEF12-3456-7890-ABCD-EF1234567890", "1-2-3-4-5", "invalid"})
    void rejectsNonCanonicalUuids(String value) {
        assertNull(MediaNames.parseModernPath("/media/test-project/2026-12/" + value));
    }
}
