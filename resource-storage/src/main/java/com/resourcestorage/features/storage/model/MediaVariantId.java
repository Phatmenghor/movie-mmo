package com.resourcestorage.features.storage.model;

import com.resourcestorage.features.storage.enums.Variant;

import jakarta.persistence.*;

import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaVariantId implements Serializable {
    private UUID assetId;

    @Enumerated(EnumType.STRING)
    private Variant size;
}
