package com.movie.features.media.repository;

import com.movie.features.media.models.MediaCleanup;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface MediaCleanupRepository extends Repository<MediaCleanup, String> {
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtext('media'))", nativeQuery = true)
    int lockReferences();

    @Modifying
    @Query(
            value = "INSERT INTO media_cleanup(path) VALUES (:path) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    void queue(String path);
}
