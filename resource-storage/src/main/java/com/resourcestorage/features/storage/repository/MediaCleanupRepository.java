package com.resourcestorage.features.storage.repository;

import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.features.storage.model.MediaCleanup;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MediaCleanupRepository extends JpaRepository<MediaCleanup, String> {
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtext('media'))", nativeQuery = true)
    int lockReferences();

    @Query("select j.path from MediaCleanup j order by j.path limit 50")
    List<String> ready();

    @Modifying
    @Query(
            value = "INSERT INTO media_cleanup(path) VALUES (:path) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    void queue(String path);

    String QUEUE_PROJECT =
            """
            INSERT INTO media_cleanup(path)
            SELECT a.path FROM media_assets a WHERE a.project=:project AND NOT EXISTS (
                SELECT 1 FROM media_record_references r WHERE r.id=CAST(a.id AS text)
            ) ON CONFLICT DO NOTHING
            """;

    @Modifying
    @Query(value = QUEUE_PROJECT, nativeQuery = true)
    int queueProject(String project);

    @Query(
            value =
                    "WITH queued AS ("
                            + QUEUE_PROJECT
                            + " RETURNING path) SELECT a.* FROM media_assets a JOIN queued q ON"
                            + " q.path = a.path ORDER BY a.path",
            nativeQuery = true)
    List<MediaAsset> queueProjectAssets(String project);

    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO media_cleanup(path)
                    SELECT a.path FROM media_assets a WHERE a.project=:project AND a.storage_month IS NOT NULL
                    AND a.created_at < now() - interval '1 day'
                    AND NOT EXISTS (SELECT 1 FROM media_record_references r WHERE r.id=CAST(a.id AS text))
                    ON CONFLICT DO NOTHING
                    """,
            nativeQuery = true)
    void queueAbandoned(String project);
}
