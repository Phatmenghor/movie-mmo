package com.movie.features.masterdata.repository;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MediaCleanupRepository {
    private final JdbcTemplate jdbc;

    public void softDelete(String path) {
        jdbc.update(
                "UPDATE media_assets SET is_deleted = true WHERE path = ? AND is_deleted = false",
                path);
    }
}
