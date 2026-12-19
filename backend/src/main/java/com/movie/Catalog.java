package com.movie;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class Catalog {
    private static final String MOVIES = """
            SELECT m.*,g.name AS genre,
            (SELECT count(*) FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id
             WHERE s.movie_id=m.id AND s.enabled AND p.enabled AND s.status<>'BROKEN') AS source_count
            FROM movies m LEFT JOIN genres g ON g.id=m.genre_id
            """;
    private static final String MEDIA_ID = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private final JdbcTemplate db;
    private final Security auth;
    private final String storage;
    private final String mediaKey;
    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final Map<String, Integer> loginAttempts = new ConcurrentHashMap<>();

    Catalog(JdbcTemplate db, Security auth, ObjectMapper mapper, @Value("${MEDIA_INTERNAL_URL:http://localhost:8090}") String storage,
            @Value("${MEDIA_KEY}") String mediaKey) {
        this.db = db;
        this.auth = auth;
        this.storage = storage;
        this.mediaKey = mediaKey;
        this.mapper = mapper;
    }

    record Credentials(String email, String password) {}
    record Genre(String name) {}
    record Movie(String title, String synopsis, Integer release_year, BigDecimal rating, Long genre_id,
                 boolean featured, boolean trending, boolean published, String poster, String backdrop,
                 String thumbnail) {}
    record Ad(String title, String slot_id, String placement, String banner, String script_url,
              String target_url, boolean enabled) {}
    record User(String email, String password, String role, Boolean enabled) {}

    @PostMapping("/auth/login")
    Map<String, Object> login(@RequestBody Credentials credentials, HttpServletRequest request) {
        if (loginAttempts.merge(request.getRemoteAddr(), 1, Integer::sum) > 20) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Try again in a minute");
        }
        var session = auth.login(credentials.email(), credentials.password());
        if (session == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        return session;
    }

    @Scheduled(fixedRate = 60000)
    void clearLoginAttempts() {
        loginAttempts.clear();
    }

    @GetMapping("/admin/session")
    Map<String, Object> session(Authentication actor) {
        return Map.of("id", actor.getName(), "role", actor.getAuthorities().iterator().next().getAuthority().substring(5));
    }

    @GetMapping("/movies")
    List<Map<String, Object>> movies(@RequestParam(defaultValue = "") String q,
                                    @RequestParam(required = false) Long genre,
                                    @RequestParam(defaultValue = "latest") String sort,
                                    @RequestParam(defaultValue = "0") int page) {
        if (page < 0 || page > 100000) throw bad("Invalid page");
        String ordering = switch (sort) {
            case "rating" -> "m.rating DESC, m.id DESC";
            case "trending" -> "m.trending DESC, m.id DESC";
            default -> "m.id DESC";
        };
        return db.queryForList(MOVIES + """
                WHERE m.published AND position(lower(?) in lower(m.title)) > 0
                AND (CAST(? AS bigint) IS NULL OR genre_id=?)
                ORDER BY """ + " " + ordering + " LIMIT 24 OFFSET ?", q.strip(), genre, genre, page * 24);
    }

    @GetMapping("/movies/home")
    Map<String, Object> home() {
        return Map.of(
                "featured", db.queryForList(MOVIES + " WHERE m.published AND m.featured ORDER BY m.id DESC LIMIT 6"),
                "trending", db.queryForList(MOVIES + " WHERE m.published AND m.trending ORDER BY m.id DESC LIMIT 8"),
                "latest", db.queryForList(MOVIES + " WHERE m.published ORDER BY m.id DESC LIMIT 8"),
                "top", db.queryForList(MOVIES + " WHERE m.published ORDER BY m.rating DESC, m.id DESC LIMIT 8"));
    }

    @GetMapping("/movies/{id}")
    Map<String, Object> movie(@PathVariable long id) {
        return one(MOVIES + " WHERE m.id=? AND m.published", id);
    }

    @GetMapping("/genres")
    List<Map<String, Object>> genres() {
        return db.queryForList("SELECT * FROM genres ORDER BY name");
    }

    @GetMapping("/ads")
    List<Map<String, Object>> ads() {
        return db.queryForList("""
                SELECT id,title,slot_id,placement,banner,script_url,target_url FROM ads WHERE enabled
                AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true') ORDER BY id
                """);
    }

    @PostMapping("/ads/{id}/{event:impression|click}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void event(@PathVariable long id, @PathVariable String event) {
        String counter = event.equals("click") ? "clicks" : "impressions";
        changed(db.update("UPDATE ads SET " + counter + "=" + counter + """
                +1 WHERE id=? AND enabled
                AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true')
                """, id));
    }

    @GetMapping("/admin/movies")
    List<Map<String, Object>> adminMovies() {
        return db.queryForList(MOVIES + " ORDER BY m.id DESC");
    }

    @PostMapping("/admin/movies")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    Map<String, Object> createMovie(@RequestBody Movie movie) {
        return saveMovie(null, movie);
    }

    @PutMapping("/admin/movies/{id}")
    @Transactional
    Map<String, Object> updateMovie(@PathVariable long id, @RequestBody Movie movie) {
        return saveMovie(id, movie);
    }

    private Map<String, Object> saveMovie(Long id, Movie movie) {
        lock("media");
        var old = id == null ? Map.<String,Object>of() : one("SELECT * FROM movies WHERE id=?", id);
        String poster = asset(movie.poster(), "posters");
        String backdrop = asset(movie.backdrop(), "banners");
        String thumbnail = asset(movie.thumbnail(), "thumbnails");
        if (movie.release_year() == null || movie.release_year() < 1888 || movie.release_year() > 2200
                || movie.rating() == null || movie.rating().compareTo(BigDecimal.ZERO) < 0
                || movie.rating().compareTo(BigDecimal.TEN) > 0) throw bad("Check release year and rating");
        if (movie.published() && !Boolean.TRUE.equals(old.get("published")) && id != null && db.queryForObject(
                "SELECT count(*) FROM movie_video_sources WHERE movie_id=? AND enabled", Long.class, id) == 0) {
            throw bad("Add at least one video source before publishing");
        }
        var values = new Object[]{required(movie.title(), 200), required(movie.synopsis(), 12000), movie.release_year(),
                movie.rating(), movie.genre_id(), movie.featured(), movie.trending(), movie.published(),
                poster, backdrop, thumbnail};
        if (id == null) {
            if (movie.published()) throw bad("Save the movie as a draft, add a video source, then publish it");
            return db.queryForMap("""
                    INSERT INTO movies(title,synopsis,release_year,rating,genre_id,featured,trending,published,
                    poster,backdrop,thumbnail) VALUES (?,?,?,?,?,?,?,?,?,?,?) RETURNING *
                    """, values);
        }
        var args = Arrays.copyOf(values, values.length + 1);
        args[values.length] = id;
        var saved = db.queryForMap("""
                UPDATE movies SET (title,synopsis,release_year,rating,genre_id,featured,trending,published,
                poster,backdrop,thumbnail)=(?,?,?,?,?,?,?,?,?,?,?) WHERE id=? RETURNING *
                """, args);
        queueReplaced(old, saved, "poster", "backdrop", "thumbnail");
        return saved;
    }

    @DeleteMapping("/admin/movies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deleteMovie(@PathVariable long id) {
        lock("media");
        queueReplaced(one("DELETE FROM movies WHERE id=? RETURNING *", id), Map.of(), "poster", "backdrop", "thumbnail");
    }

    @PostMapping("/admin/genres")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> createGenre(@RequestBody Genre genre) {
        return db.queryForMap("INSERT INTO genres(name) VALUES (?) RETURNING *", required(genre.name(), 80));
    }

    @PutMapping("/admin/genres/{id}")
    Map<String, Object> updateGenre(@PathVariable long id, @RequestBody Genre genre) {
        return one("UPDATE genres SET name=? WHERE id=? RETURNING *", required(genre.name(), 80), id);
    }

    @DeleteMapping("/admin/genres/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteGenre(@PathVariable long id) {
        changed(db.update("DELETE FROM genres WHERE id=?", id));
    }

    @GetMapping("/admin/ads")
    List<Map<String, Object>> adminAds() {
        return db.queryForList("SELECT * FROM ads ORDER BY id");
    }

    @GetMapping("/admin/ads/settings")
    Map<String, Boolean> settings() {
        return Map.of("enabled", Boolean.parseBoolean(db.queryForObject("SELECT value FROM settings WHERE key='ads.enabled'", String.class)));
    }

    @PutMapping("/admin/ads/settings")
    Map<String, Boolean> updateSettings(@RequestBody Map<String, Boolean> settings) {
        boolean enabled = Boolean.TRUE.equals(settings.get("enabled"));
        db.update("UPDATE settings SET value=? WHERE key='ads.enabled'", Boolean.toString(enabled));
        return Map.of("enabled", enabled);
    }

    @PostMapping("/admin/ads")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    Map<String, Object> createAd(@RequestBody Ad ad) {
        return saveAd(null, ad);
    }

    @PutMapping("/admin/ads/{id}")
    @Transactional
    Map<String, Object> updateAd(@PathVariable long id, @RequestBody Ad ad) {
        return saveAd(id, ad);
    }

    private Map<String, Object> saveAd(Long id, Ad ad) {
        lock("media");
        String placement = required(ad.placement(), 10);
        if (!List.of("header", "sidebar", "inline").contains(placement)) throw bad("Invalid placement");
        String banner = asset(ad.banner(), "advertisements");
        String script = https(ad.script_url());
        String target = https(ad.target_url());
        String title = required(ad.title(), 150);
        String slot = required(ad.slot_id(), 100);
        if (id == null) return db.queryForMap("""
                INSERT INTO ads(title,slot_id,placement,banner,script_url,target_url,enabled)
                VALUES (?,?,?,?,?,?,?) RETURNING *
                """, title, slot, placement, banner, script, target, ad.enabled());
        var old = one("SELECT * FROM ads WHERE id=?", id);
        var saved = one("UPDATE ads SET (title,slot_id,placement,banner,script_url,target_url,enabled)=(?,?,?,?,?,?,?) WHERE id=? RETURNING *",
                title, slot, placement, banner, script, target, ad.enabled(), id);
        queueReplaced(old, saved, "banner");
        return saved;
    }

    @DeleteMapping("/admin/ads/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deleteAd(@PathVariable long id) {
        lock("media");
        queueReplaced(one("DELETE FROM ads WHERE id=? RETURNING *", id), Map.of(), "banner");
    }

    @GetMapping("/admin/users")
    List<Map<String, Object>> users() {
        return db.queryForList("SELECT id,email,role,enabled FROM users ORDER BY id");
    }

    @PostMapping("/admin/users")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> createUser(@RequestBody User user) {
        validateUser(user, true);
        return db.queryForMap("INSERT INTO users(email,password_hash,role,enabled) VALUES (?,?,?,?) RETURNING id,email,role,enabled",
                user.email().toLowerCase(Locale.ROOT), auth.hash(user.password()), user.role(), user.enabled());
    }

    @PutMapping("/admin/users/{id}")
    Map<String, Object> updateUser(@PathVariable long id, @RequestBody User user, Authentication actor) {
        validateUser(user, false);
        if (actor.getName().equals(Long.toString(id)) && (!user.enabled() || !user.role().equals("ADMIN"))) {
            throw bad("Your account must remain an enabled admin");
        }
        return one("""
                UPDATE users SET email=?, password_hash=COALESCE(?,password_hash), role=?, enabled=?
                WHERE id=? RETURNING id,email,role,enabled
                """, user.email().toLowerCase(Locale.ROOT),
                optional(user.password()) == null ? null : auth.hash(user.password()), user.role(), user.enabled(), id);
    }

    @DeleteMapping("/admin/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteUser(@PathVariable long id, Authentication actor) {
        if (actor.getName().equals(Long.toString(id))) throw bad("You cannot delete your own account");
        changed(db.update("DELETE FROM users WHERE id=?", id));
    }

    private void validateUser(User user, boolean creating) {
        if (!Security.validEmail(user.email()) || user.enabled() == null
                || !("ADMIN".equals(user.role()) || "EDITOR".equals(user.role()))
                || ((creating || optional(user.password()) != null) && !Security.validPassword(user.password()))) {
            throw bad("Check email, role, account status and password (12–72 bytes)");
        }
    }

    @GetMapping("/admin/storage")
    Map<String, Object> storage() throws java.io.IOException {
        var response = media("GET", "/internal/metrics");
        if (response.statusCode() != 200) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Storage metrics unavailable");
        }
        JsonNode metrics = mapper.readTree(response.body());
        return Map.of("metrics", metrics,
                "pendingCleanup", db.queryForObject("SELECT count(*) FROM media_cleanup", Long.class));
    }

    @Scheduled(fixedDelay = 10000)
    @Transactional
    public void cleanMedia() {
        lock("media");
        var queued = db.queryForList("SELECT path FROM media_cleanup ORDER BY path LIMIT 10", String.class);
        for (String path : queued) {
            boolean inUse = Boolean.TRUE.equals(db.queryForObject("""
                    SELECT EXISTS(SELECT 1 FROM movies WHERE ? IN (poster,backdrop,thumbnail))
                    OR EXISTS(SELECT 1 FROM ads WHERE banner=?)
                    """, Boolean.class, path, path));
            if (inUse || media("DELETE", "/internal" + path).statusCode() < 300) {
                db.update("DELETE FROM media_cleanup WHERE path=?", path);
            }
        }
    }

    /** Removes stored images that no record references and that are older than a day (abandoned uploads). */
    @Scheduled(initialDelay = 120000, fixedDelay = 3600000)
    @Transactional
    public void sweepOrphans() {
        lock("media");
        var response = media("GET", "/internal/images");
        if (response.statusCode() != 200) return;
        try {
            for (JsonNode image : mapper.readTree(response.body())) {
                String path = image.get("path").asText();
                if (java.time.Instant.parse(image.get("modified").asText()).isAfter(java.time.Instant.now().minus(Duration.ofHours(24)))) continue;
                String id = path.substring(path.lastIndexOf('/') + 1);
                boolean inUse = Boolean.TRUE.equals(db.queryForObject("""
                        SELECT EXISTS(SELECT 1 FROM movies WHERE position(? in COALESCE(poster,'')||' '||COALESCE(backdrop,'')||' '||COALESCE(thumbnail,'')) > 0)
                        OR EXISTS(SELECT 1 FROM ads WHERE position(? in COALESCE(banner,'')) > 0)
                        """, Boolean.class, id, id));
                if (!inUse) media("DELETE", "/internal" + path);
            }
        } catch (java.io.IOException exception) {
            // Next run retries.
        }
    }

    private void queueReplaced(Map<String, Object> previous, Map<String, Object> current, String... fields) {
        for (String field : fields) {
            Object old = previous.get(field);
            if (old != null && !Objects.equals(old, current.get(field))) {
                db.update("INSERT INTO media_cleanup(path) VALUES (?) ON CONFLICT DO NOTHING", old);
            }
        }
    }

    private void lock(String resource) {
        db.queryForList("SELECT pg_advisory_xact_lock(hashtext(?))", resource);
    }

    private HttpResponse<String> media(String method, String path) {
        try {
            return client.send(HttpRequest.newBuilder(URI.create(storage + path)).timeout(Duration.ofSeconds(5))
                    .header("X-Media-Key", mediaKey).method(method, HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Media service interrupted");
        } catch (java.io.IOException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Media service unavailable");
        }
    }

    private String asset(String value, String category) {
        value = optional(value);
        if (value == null) return null;
        if (value.matches("https?://[^/]+/media/.*")) {
            try {
                value = URI.create(value).getPath();
            } catch (IllegalArgumentException exception) {
                throw bad("Invalid media URL");
            }
        }
        boolean current = value.matches("/media/images/(" + category + "|general)/" + MEDIA_ID);
        boolean legacy = value.matches("/media/photos/" + MEDIA_ID + "\\.(png|jpg|webp)");
        if (!current && !legacy) throw bad("Invalid image path");
        int status = media("HEAD", value).statusCode();
        if (status != 200) throw bad("Image does not exist");
        return value;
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
