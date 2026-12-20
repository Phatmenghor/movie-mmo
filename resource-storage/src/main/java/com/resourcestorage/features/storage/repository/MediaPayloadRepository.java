package com.resourcestorage.features.storage.repository;

import com.resourcestorage.features.storage.enums.Variant;
import com.resourcestorage.features.storage.model.MediaVariant;
import com.resourcestorage.features.storage.model.MediaVariantId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface MediaPayloadRepository extends JpaRepository<MediaVariant, MediaVariantId> {
    interface Descriptor {
        Variant getSize();

        long getBytes();

        String getEtag();

        String getFileKey();
    }

    @Query(
            """
            select v.id.size as size, v.bytes as bytes, v.etag as etag, v.fileKey as fileKey
            from MediaVariant v where v.id.assetId = :id
            """)
    List<Descriptor> descriptors(UUID id);

    @Query("select v.body from MediaVariant v where v.id.assetId = :id and v.id.size = :size")
    byte[] bytes(UUID id, Variant size);
}
