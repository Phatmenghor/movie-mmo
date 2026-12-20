package com.movie.features.masterdata.repository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class CacheRevisionRepository {
    private final JdbcTemplate jdbc;

    public UUID revision() {
        return DataAccessUtils.singleResult(
                jdbc.queryForList(
                        "SELECT revision FROM public_cache_revision WHERE singleton = true",
                        UUID.class));
    }
}
