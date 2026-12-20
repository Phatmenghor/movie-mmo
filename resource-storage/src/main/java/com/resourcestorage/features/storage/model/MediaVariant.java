package com.resourcestorage.features.storage.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "media_variants")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaVariant {
    @EmbeddedId
    private MediaVariantId id;
    private int width;
    private int height;
    private long bytes;
    private String etag;
    private String fileKey;
    private byte[] body;
}
