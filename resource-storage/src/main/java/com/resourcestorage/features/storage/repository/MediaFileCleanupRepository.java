package com.resourcestorage.features.storage.repository;

import com.resourcestorage.features.storage.model.MediaFileCleanup;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MediaFileCleanupRepository extends JpaRepository<MediaFileCleanup, String> {
    @Query(
            value =
                    """
                    SELECT file_key FROM media_file_cleanup ORDER BY file_key LIMIT 100 FOR UPDATE SKIP LOCKED
                    """,
            nativeQuery = true)
    List<String> lockBatch();

    @Modifying
    @Query(
            value = "INSERT INTO media_file_cleanup(file_key) VALUES (:key) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    void queue(String key);
}
