package com.resourcestorage.features.storage.repository;

import com.resourcestorage.features.storage.model.MediaAsset;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface MediaAssetRepository
        extends JpaRepository<MediaAsset, UUID>, JpaSpecificationExecutor<MediaAsset> {
    interface CategoryTotals {
        String getCategory();

        long getCount();

        long getBytes();
    }

    @Query(
            value =
                    """
                    SELECT a.category, count(*) AS count, coalesce(sum(v.bytes),0) AS bytes
                    FROM media_assets a LEFT JOIN LATERAL (
                        SELECT coalesce(sum(bytes),a.decoded_bytes) AS bytes FROM media_variants WHERE asset_id=a.id
                    ) v ON true WHERE a.project=:project GROUP BY a.category
                    """,
            nativeQuery = true)
    List<CategoryTotals> measure(String project);

    @Query(
            value =
                    "SELECT EXISTS (SELECT 1 FROM media_record_references WHERE id=CAST(:id AS"
                            + " text))",
            nativeQuery = true)
    boolean referenced(UUID id);

    @Query(
            value =
                    """
                    SELECT EXISTS (
                        SELECT 1 FROM media_assets a JOIN media_record_references r ON r.id=CAST(a.id AS text)
                        WHERE a.project=:project
                    )
                    """,
            nativeQuery = true)
    boolean projectReferenced(String project);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO media_assets(id,path,content_type,decoded_bytes,etag,project,category,filename,width,height)
                    SELECT :id,:path,:type,:bytes,:etag,:project,:category,:filename,:width,:height
                    WHERE NOT EXISTS (SELECT 1 FROM media_file_cleanup WHERE file_key=:metadata)
                    AND EXISTS (SELECT 1 FROM media_projects WHERE code=:project AND deletion_requested_at IS NULL FOR SHARE)
                    ON CONFLICT (id) DO UPDATE SET
                        filename=excluded.filename,width=excluded.width,height=excluded.height,category=excluded.category
                        WHERE media_assets.storage_month IS NULL AND media_assets.width IS NULL
                    """,
            nativeQuery = true)
    void indexLegacy(
            UUID id,
            String path,
            String type,
            long bytes,
            String etag,
            String project,
            String category,
            String filename,
            int width,
            int height,
            String metadata);
}
