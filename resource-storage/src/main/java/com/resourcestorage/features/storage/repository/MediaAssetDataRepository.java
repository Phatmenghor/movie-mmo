package com.resourcestorage.features.storage.repository;

import com.resourcestorage.features.storage.model.MediaAssetData;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface MediaAssetDataRepository extends JpaRepository<MediaAssetData, UUID> {
    @Query("select a.base64Data from MediaAssetData a where a.id = :id")
    Optional<String> mainBytes(UUID id);

    @Query(
            """
            select a.smallFileKey as fileKey, a.smallBase64Data as base64,
                   'image/jpeg' as contentType
            from MediaAssetData a where a.id = :id
            and (a.smallFileKey is not null or a.smallBase64Data is not null)
            """)
    Optional<VariantPayload> small(UUID id);

    @Query(
            """
            select a.originalFileKey as fileKey, a.originalBase64Data as base64,
                   a.originalContentType as contentType
            from MediaAssetData a where a.id = :id
            and (a.originalFileKey is not null or a.originalBase64Data is not null)
            """)
    Optional<VariantPayload> original(UUID id);

    interface VariantPayload {
        String getFileKey();

        String getBase64();

        String getContentType();
    }
}
