package com.movie.features.catalog.repository;

import com.movie.features.catalog.dto.CatalogDtos.*;
import com.movie.features.catalog.mapper.CatalogMapper;
import com.movie.shared.pagination.PaginationUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import java.util.function.Function;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class CatalogRepository {
    private final JdbcTemplate db;
    private final CatalogMapper mapper;
    public CatalogRepository(JdbcTemplate db, CatalogMapper mapper) { this.db = db; this.mapper = mapper; }
    public static final String MOVIES = """
            SELECT m.*,g.name AS genre,g.name_km AS genre_km,
            (SELECT count(*) FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id
             WHERE s.movie_id=m.id AND s.enabled AND p.enabled AND s.status<>'BROKEN') AS source_count
            FROM movies m LEFT JOIN genres g ON g.id=m.genre_id
            """;
    public List<MovieResponse> movies(MovieQuery query) {
        String ordering = switch (query.sort()) {
            case "rating" -> "m.rating DESC, m.id DESC";
            case "trending" -> "m.trending DESC, m.id DESC";
            default -> "m.id DESC";
        };
        return db.queryForList(MOVIES + """
                WHERE m.published AND (position(lower(?) in lower(m.title)) > 0 OR position(lower(?) in lower(coalesce(m.title_km,''))) > 0)
                AND (CAST(? AS bigint) IS NULL OR genre_id=?)
                ORDER BY """ + " " + ordering + " LIMIT 24 OFFSET ?", query.q().strip(), query.q().strip(),
                query.genre(), query.genre(), query.page() * 24).stream().map(mapper::movie).toList();
    }

    public HomeResponse home() {
        return new HomeResponse(
                movieRows("m.featured ORDER BY m.id DESC LIMIT 6"),
                movieRows("m.trending ORDER BY m.id DESC LIMIT 8"),
                movieRows("true ORDER BY m.id DESC LIMIT 8"),
                movieRows("true ORDER BY m.rating DESC, m.id DESC LIMIT 8"));
    }

    private List<MovieResponse> movieRows(String condition) {
        return db.queryForList(MOVIES + " WHERE m.published AND " + condition).stream().map(mapper::movie).toList();
    }

    public MovieResponse movie(long id) {
        return mapper.movie(one(MOVIES + " WHERE m.id=? AND m.published", id));
    }

    public MovieResponse adminMovie(long id) {
        return mapper.movie(one(MOVIES + " WHERE m.id=?", id));
    }

    public List<GenreResponse> genres() {
        return db.queryForList("SELECT * FROM genres ORDER BY name").stream().map(mapper::genre).toList();
    }

    public List<AdResponse> ads() {
        return db.queryForList("""
                SELECT id,public_id,title,title_km,slot_id,placement,banner,script_url,target_url,enabled FROM ads WHERE enabled
                AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true') ORDER BY id
                """).stream().map(mapper::ad).toList();
    }

    public Page<MovieResponse> searchMovies(MovieFilter filter) {
        var conditions = new ArrayList<String>();
        var values = new ArrayList<Object>();
        if (filter.getGenreId() != null) {
            conditions.add("m.genre_id=?");
            values.add(filter.getGenreId());
        }
        if (filter.getStatus() != null) {
            conditions.add("m.published=?");
            values.add("PUBLISHED".equals(filter.getStatus()));
        }
        return page(filter, MOVIES, "m.id", "m.title", "m.title_km", conditions, values, mapper::movie);
    }

    public Page<GenreResponse> searchGenres(CatalogFilter filter) {
        return page(filter, "SELECT * FROM genres g", "g.id", "g.name", "g.name_km", new ArrayList<>(), new ArrayList<>(), mapper::genre);
    }

    public Page<AdResponse> searchAds(AdFilter filter) {
        var conditions = new ArrayList<String>();
        var values = new ArrayList<Object>();
        if (filter.getStatus() != null) {
            conditions.add("a.enabled=?");
            values.add("ENABLED".equals(filter.getStatus()));
        }
        return page(filter, "SELECT * FROM ads a", "a.id", "a.title", "a.title_km", conditions, values, mapper::ad);
    }

    private <T> Page<T> page(CatalogFilter filter, String select, String id, String title, String khmer,
                            List<String> conditions, List<Object> values, Function<Map<String, Object>, T> map) {
        String localized = "km".equals(filter.getLocale()) ? "coalesce(nullif(" + khmer + ",'')," + title + ")" : title;
        var pageable = PaginationUtils.createPageable(filter, Map.of("title", localized, "id", id), localized, id);
        String search = filter.getSearch() == null ? "" : filter.getSearch().strip();
        if (!search.isEmpty()) {
            conditions.add("(position(lower(?) in lower(" + title + ")) > 0 OR position(lower(?) in lower(coalesce(" + khmer + ",''))) > 0)");
            values.add(search);
            values.add(search);
        }
        String query = conditions.isEmpty() ? select : select + " WHERE " + String.join(" AND ", conditions);
        long count = db.queryForObject("SELECT count(*) FROM (" + query + ") records", Long.class, values.toArray());
        String order = pageable.getSort().stream().map(column -> column.getProperty() + " " + column.getDirection().name())
                .collect(java.util.stream.Collectors.joining(", "));
        values.add(pageable.getPageSize());
        values.add(pageable.getOffset());
        var rows = db.queryForList(query + " ORDER BY " + order + " LIMIT ? OFFSET ?", values.toArray());
        return new PageImpl<>(rows.stream().map(map).toList(), pageable, count);
    }

    private Map<String, Object> one(String sql, Object... args) {
        var rows = db.queryForList(sql, args);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        return rows.getFirst();
    }

}
