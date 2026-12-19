package com.movie.features.video.repository;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class VideoRepository {
    private final JdbcTemplate db;
    public VideoRepository(JdbcTemplate db) { this.db = db; }

    private static final String PROVIDERS = """
            SELECT p.id, p.provider_code, p.display_name, p.enabled, p.priority, p.configuration::text AS configuration,
            p.manual_upload_enabled, p.auto_upload_available, p.connection_status, p.last_verified_at,
            COALESCE(h.health_status,'UNKNOWN') AS health_status, COALESCE(h.failure_count,0) AS failure_count,
            h.last_error_code, h.last_checked_at
            FROM video_providers p LEFT JOIN video_provider_health h ON h.provider_id=p.id""";

    private static final String SOURCES = """
            SELECT s.id, s.movie_id, p.provider_code AS provider, s.provider_id, s.external_video_id, s.source_url, s.embed_url,
            s.display_name, s.priority, s.enabled, s.status, s.duration_seconds, s.last_checked_at, s.last_success_at
            FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id""";

    public boolean uploadEnabled(String provider) {
        return Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM video_providers WHERE enabled AND provider_code=?)", Boolean.class, provider));
    }

    public boolean movieExists(long movieId) {
        return Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM movies WHERE id=?)", Boolean.class, movieId));
    }

    public List<Map<String, Object>> providers() {
        return db.queryForList(PROVIDERS + " ORDER BY p.priority, p.id");
    }

    public Map<String, Object> provider(long id) {
        return one(PROVIDERS + " WHERE p.id=?", id);
    }

    public List<Map<String, Object>> movieSources(long id) {
        return db.queryForList(SOURCES + " WHERE s.movie_id=? ORDER BY s.priority,s.id", id);
    }

    public Map<String, Object> source(long id) {
        return one(SOURCES + " WHERE s.id=?", id);
    }

    public Map<String, Object> source(long movieId, long id) {
        return one(SOURCES + " WHERE s.id=? AND s.movie_id=?", id, movieId);
    }

    public List<Map<String, Object>> publishedSources(long id) {
        one("SELECT id FROM movies WHERE id=? AND published", id);
        return db.queryForList("""
                SELECT s.id, p.provider_code AS provider, s.display_name, s.embed_url, s.external_video_id, s.priority, s.duration_seconds,
                COALESCE(h.health_status,'UNKNOWN') AS health
                FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id
                LEFT JOIN video_provider_health h ON h.provider_id=p.id
                WHERE s.movie_id=? AND s.enabled AND p.enabled AND s.status<>'BROKEN'
                ORDER BY (COALESCE(h.health_status,'UNKNOWN')='DOWN'), s.priority, p.priority, s.id""", id);
    }

    private Map<String, Object> one(String sql, Object... args) {
        var rows = db.queryForList(sql, args);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        return rows.getFirst();
    }
}
