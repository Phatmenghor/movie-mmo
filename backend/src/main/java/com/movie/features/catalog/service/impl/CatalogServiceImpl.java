package com.movie.features.catalog.service.impl;

import com.movie.features.catalog.dto.CatalogDtos.*;
import com.movie.features.catalog.service.CatalogService;
import com.movie.features.catalog.repository.CatalogRepository;
import com.movie.features.catalog.mapper.CatalogMapper;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;
import com.movie.features.media.service.MediaService;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.stereotype.Service
public class CatalogServiceImpl implements CatalogService {
    private final JdbcTemplate db;
    private final MediaService media;
    private final CatalogRepository repository;
    private final CatalogMapper mapper;
    private final PaginationMapper pagination;

    public CatalogServiceImpl(JdbcTemplate db, MediaService media, CatalogRepository repository, CatalogMapper mapper, PaginationMapper pagination) {
        this.db = db;
        this.media = media;
        this.repository = repository;
        this.mapper = mapper;
        this.pagination = pagination;
    }

    @Override
    public void event(long id, String event) {
        String counter = event.equals("click") ? "clicks" : "impressions";
        changed(db.update("UPDATE ads SET " + counter + "=" + counter + """
                +1 WHERE id=? AND enabled
                AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true')
                """, id));
    }

    @Override
    public PaginationResponse<MovieResponse> searchMovies(MovieFilter filter) {
        return pagination.toPaginationResponse(repository.searchMovies(filter));
    }

    @Transactional
    @Override
    public MovieResponse createMovie(Movie movie) {
        var created = saveMovie(null, movie);
        return repository.adminMovie(((Number) created.get("id")).longValue());
    }

    @Transactional
    @Override
    public MovieResponse updateMovie(long id, Movie movie) {
        saveMovie(id, movie);
        return repository.adminMovie(id);
    }

    private Map<String, Object> saveMovie(Long id, Movie movie) {
        media.lock();
        var old = id == null ? Map.<String,Object>of() : one("SELECT * FROM movies WHERE id=?", id);
        String poster = media.asset(movie.poster(), "posters");
        String backdrop = media.asset(movie.backdrop(), "banners");
        String thumbnail = media.asset(movie.thumbnail(), "thumbnails");
        if (movie.release_year() == null || movie.release_year() < 1888 || movie.release_year() > 2200
                || movie.rating() == null || movie.rating().compareTo(BigDecimal.ZERO) < 0
                || movie.rating().compareTo(BigDecimal.TEN) > 0) throw bad("Check release year and rating");
        if (movie.published() && !Boolean.TRUE.equals(old.get("published")) && id != null && db.queryForObject(
                "SELECT count(*) FROM movie_video_sources WHERE movie_id=? AND enabled", Long.class, id) == 0) {
            throw bad("Add at least one video source before publishing");
        }
        var values = new Object[]{required(movie.title(), 200), required(movie.synopsis(), 12000), movie.release_year(),
                movie.rating(), movie.genre_id(), movie.featured(), movie.trending(), movie.published(),
                poster, backdrop, thumbnail, translated(movie.title_km(), 200, old.get("title_km")), translated(movie.synopsis_km(), 12000, old.get("synopsis_km")),
                translated(movie.summary_en(), 1000, old.get("summary_en")), translated(movie.summary_km(), 1000, old.get("summary_km"))};
        if (id == null) {
            if (movie.published()) throw bad("Save the movie as a draft, add a video source, then publish it");
            return db.queryForMap("""
                    INSERT INTO movies(title,synopsis,release_year,rating,genre_id,featured,trending,published,
                    poster,backdrop,thumbnail,title_km,synopsis_km,summary_en,summary_km) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING *
                    """, values);
        }
        var args = Arrays.copyOf(values, values.length + 1);
        args[values.length] = id;
        var saved = db.queryForMap("""
                UPDATE movies SET (title,synopsis,release_year,rating,genre_id,featured,trending,published,
                poster,backdrop,thumbnail,title_km,synopsis_km,summary_en,summary_km)=(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?), updated_at=now() WHERE id=? RETURNING *
                """, args);
        media.queueReplaced(old, saved, "poster", "backdrop", "thumbnail");
        return saved;
    }

    @Transactional
    @Override
    public void deleteMovie(long id) {
        media.lock();
        media.queueReplaced(one("DELETE FROM movies WHERE id=? RETURNING *", id), Map.of(), "poster", "backdrop", "thumbnail");
    }

    @Override
    public PaginationResponse<GenreResponse> searchGenres(CatalogFilter filter) {
        return pagination.toPaginationResponse(repository.searchGenres(filter));
    }

    private static String translated(String value, int max) {
        return value == null || value.isBlank() ? null : required(value, max);
    }

    private static String translated(String value, int max, Object previous) {
        return value == null ? (String) previous : translated(value, max);
    }

    @Transactional
    @Override
    public GenreResponse createGenre(Genre genre) {
        media.lock();
        return mapper.genre(db.queryForMap("INSERT INTO genres(name,name_km,image) VALUES (?,?,?) RETURNING *",
                required(genre.name(), 80), translated(genre.name_km(), 80), media.asset(genre.image(), "genres")));
    }

    @Transactional
    @Override
    public GenreResponse updateGenre(long id, Genre genre) {
        media.lock();
        var old = one("SELECT * FROM genres WHERE id=?", id);
        var saved = one("""
                UPDATE genres SET name=?,name_km=CASE WHEN ? THEN name_km ELSE ? END,
                image=CASE WHEN ? THEN image ELSE ? END,updated_at=now() WHERE id=? RETURNING *
                """, required(genre.name(), 80), genre.name_km() == null, translated(genre.name_km(), 80),
                genre.image() == null, media.asset(genre.image(), "genres"), id);
        media.queueReplaced(old, saved, "image");
        return mapper.genre(saved);
    }

    @Transactional
    @Override
    public void deleteGenre(long id) {
        media.lock();
        media.queueReplaced(one("DELETE FROM genres WHERE id=? RETURNING *", id), Map.of(), "image");
    }

    @Override
    public PaginationResponse<AdResponse> searchAds(AdFilter filter) {
        return pagination.toPaginationResponse(repository.searchAds(filter));
    }

    @Override
    public AdsSettingsResponse settings() {
        return new AdsSettingsResponse(Boolean.parseBoolean(db.queryForObject("SELECT value FROM settings WHERE key='ads.enabled'", String.class)));
    }

    @Override
    public AdsSettingsResponse updateSettings(AdsSettingsRequest settings) {
        boolean enabled = Boolean.TRUE.equals(settings.enabled());
        db.update("UPDATE settings SET value=? WHERE key='ads.enabled'", Boolean.toString(enabled));
        return new AdsSettingsResponse(enabled);
    }

    @Transactional
    @Override
    public AdResponse createAd(Ad ad) {
        return mapper.ad(saveAd(null, ad));
    }

    @Transactional
    @Override
    public AdResponse updateAd(long id, Ad ad) {
        return mapper.ad(saveAd(id, ad));
    }

    private Map<String, Object> saveAd(Long id, Ad ad) {
        media.lock();
        String placement = required(ad.placement(), 10);
        if (!List.of("header", "sidebar", "inline").contains(placement)) throw bad("Invalid placement");
        String banner = media.asset(ad.banner(), "advertisements");
        String script = https(ad.script_url());
        String target = https(ad.target_url());
        String title = required(ad.title(), 150);
        String slot = required(ad.slot_id(), 100);
        if (id == null) return db.queryForMap("""
                INSERT INTO ads(title,slot_id,placement,banner,script_url,target_url,enabled,title_km)
                VALUES (?,?,?,?,?,?,?,?) RETURNING *
                """, title, slot, placement, banner, script, target, ad.enabled(), translated(ad.title_km(), 150));
        var old = one("SELECT * FROM ads WHERE id=?", id);
        var saved = one("UPDATE ads SET (title,slot_id,placement,banner,script_url,target_url,enabled,title_km)=(?,?,?,?,?,?,?,?), updated_at=now() WHERE id=? RETURNING *",
                title, slot, placement, banner, script, target, ad.enabled(), translated(ad.title_km(), 150, old.get("title_km")), id);
        media.queueReplaced(old, saved, "banner");
        return saved;
    }

    @Transactional
    @Override
    public void deleteAd(long id) {
        media.lock();
        media.queueReplaced(one("DELETE FROM ads WHERE id=? RETURNING *", id), Map.of(), "banner");
    }

    private static String https(String value) {
        value = optional(value);
        if (value != null) safeUri(value);
        return value;
    }

    private static URI safeUri(String value) {
        try {
            var uri = URI.create(value);
            if (value.length() <= 2048 && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null) return uri;
        } catch (IllegalArgumentException ignored) {
            // Invalid URL is handled below.
        }
        throw bad("Enter a valid HTTPS URL");
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String required(String value, int max) {
        value = optional(value);
        if (value == null || value.length() > max) throw bad("Required text exceeds its allowed length or is missing");
        return value;
    }

    private Map<String, Object> one(String sql, Object... args) {
        var rows = db.queryForList(sql, args);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        return rows.getFirst();
    }

    private static void changed(int count) {
        if (count == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
