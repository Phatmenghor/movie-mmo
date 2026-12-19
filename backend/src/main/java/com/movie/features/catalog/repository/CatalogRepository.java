package com.movie.features.catalog.repository;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class CatalogRepository {
    private final JdbcTemplate db;
    public CatalogRepository(JdbcTemplate db) { this.db = db; }
    public static final String MOVIES = """
            SELECT m.*,g.name AS genre,g.name_km AS genre_km,
            (SELECT count(*) FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id
             WHERE s.movie_id=m.id AND s.enabled AND p.enabled AND s.status<>'BROKEN') AS source_count
            FROM movies m LEFT JOIN genres g ON g.id=m.genre_id
            """;
    public List<Map<String, Object>> movies(String q,
                                    Long genre,
                                    String sort,
                                    int page) {
        if (page < 0 || page > 100000) throw bad("Invalid page");
        String ordering = switch (sort) {
            case "rating" -> "m.rating DESC, m.id DESC";
            case "trending" -> "m.trending DESC, m.id DESC";
            default -> "m.id DESC";
        };
        return db.queryForList(MOVIES + """
                WHERE m.published AND (position(lower(?) in lower(m.title)) > 0 OR position(lower(?) in lower(coalesce(m.title_km,''))) > 0)
                AND (CAST(? AS bigint) IS NULL OR genre_id=?)
                ORDER BY """ + " " + ordering + " LIMIT 24 OFFSET ?", q.strip(), q.strip(), genre, genre, page * 24);
    }

    public Map<String, Object> home() {
        return Map.of(
                "featured", db.queryForList(MOVIES + " WHERE m.published AND m.featured ORDER BY m.id DESC LIMIT 6"),
                "trending", db.queryForList(MOVIES + " WHERE m.published AND m.trending ORDER BY m.id DESC LIMIT 8"),
                "latest", db.queryForList(MOVIES + " WHERE m.published ORDER BY m.id DESC LIMIT 8"),
                "top", db.queryForList(MOVIES + " WHERE m.published ORDER BY m.rating DESC, m.id DESC LIMIT 8"));
    }

    public Map<String, Object> movie(long id) {
        return one(MOVIES + " WHERE m.id=? AND m.published", id);
    }

    public List<Map<String, Object>> genres() {
        return db.queryForList("SELECT * FROM genres ORDER BY name");
    }

    public List<Map<String, Object>> ads() {
        return db.queryForList("""
                SELECT id,public_id,title,title_km,slot_id,placement,banner,script_url,target_url FROM ads WHERE enabled
                AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true') ORDER BY id
                """);
    }

    private Map<String, Object> one(String sql, Object... args) {
        var rows = db.queryForList(sql, args);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        return rows.getFirst();
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
