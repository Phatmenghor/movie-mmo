package com.movie.features.media.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.media.service.MediaService;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;
import com.movie.shared.pagination.PaginationUtils;
import java.util.Comparator;
import java.util.Locale;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.List;
import com.movie.features.media.dto.MediaDtos.*;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MediaServiceImpl implements MediaService {
    private static final String MEDIA_ID = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private static final Map<String, String> SORT_FIELDS = Map.of("path", "path", "size", "bytes", "modified", "modified");
    private final JdbcTemplate db;
    private final PaginationMapper pagination;
    private final String storage;
    private final String mediaKey;
    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public MediaServiceImpl(JdbcTemplate db, ObjectMapper mapper, PaginationMapper pagination,
            @Value("${MEDIA_INTERNAL_URL:http://localhost:8090}") String storage,
            @Value("${MEDIA_KEY}") String mediaKey) {
        this.db = db;
        this.storage = storage;
        this.mediaKey = mediaKey;
        this.mapper = mapper;
        this.pagination = pagination;
    }

    @Override
    public PaginationResponse<AssetResponse> mediaAssets(AssetFilter filter) throws java.io.IOException {
        var response = media("GET", "/internal/images");
        if (response.statusCode() != 200) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Storage unavailable");
        List<AssetResponse> all = mapper.readValue(response.body(), new com.fasterxml.jackson.core.type.TypeReference<>() {});
        var page = PaginationUtils.createPageable(filter, SORT_FIELDS, "modified", "path");
        var order = page.getSort().iterator().next();
        Comparator<AssetResponse> comparator = switch (order.getProperty()) {
            case "bytes" -> Comparator.comparingLong(AssetResponse::bytes);
            case "modified" -> Comparator.comparing(AssetResponse::modified);
            default -> Comparator.comparing(AssetResponse::path);
        };
        comparator = comparator.thenComparing(AssetResponse::path);
        if (order.getDirection() == Sort.Direction.DESC) comparator = comparator.reversed();
        String term = Objects.toString(filter.getSearch(), "").strip().toLowerCase(Locale.ROOT);
        var matching = all.stream().filter(asset -> asset.path().contains(term)).sorted(comparator).toList();
        int offset = (int) Math.min(page.getOffset(), matching.size());
        var rows = matching.subList(offset, Math.min(offset + page.getPageSize(), matching.size()));
        return pagination.toPaginationResponse(new PageImpl<>(rows, page, matching.size()));
    }

    @Override
    public StorageResponse storage() throws java.io.IOException {
        var response = media("GET", "/internal/metrics");
        if (response.statusCode() != 200) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Storage metrics unavailable");
        }
        var metrics = mapper.readValue(response.body(), StorageMetrics.class);
        return new StorageResponse(metrics, db.queryForObject("SELECT count(*) FROM media_cleanup", Long.class));
    }

    @Scheduled(fixedDelay = 10000)
    @Transactional
    public void cleanMedia() {
        lock();
        var queued = db.queryForList("SELECT path FROM media_cleanup ORDER BY path LIMIT 10", String.class);
        for (String path : queued) {
            String id = assetId(path);
            boolean inUse = referenced(id);
            if (inUse || media("DELETE", "/internal" + path).statusCode() < 300) {
                if (!inUse) db.update("DELETE FROM media_assets WHERE id=?::uuid", id);
                db.update("DELETE FROM media_cleanup WHERE path=?", path);
            }
        }
    }

    /** Removes stored images that no record references and that are older than a day (abandoned uploads). */
    @Scheduled(initialDelay = 120000, fixedDelay = 3600000)
    @Transactional
    public void sweepOrphans() {
        lock();
        var response = media("GET", "/internal/images");
        if (response.statusCode() != 200) return;
        try {
            for (JsonNode image : mapper.readTree(response.body())) {
                String path = image.get("path").asText();
                if (java.time.Instant.parse(image.get("modified").asText()).isAfter(java.time.Instant.now().minus(Duration.ofHours(24)))) continue;
                String id = path.substring(path.lastIndexOf('/') + 1);
                if (!referenced(id) && media("DELETE", "/internal" + path).statusCode() < 300)
                    db.update("DELETE FROM media_assets WHERE id=?::uuid", id);
            }
        } catch (java.io.IOException exception) {
            // Next run retries.
        }
    }

    @Override
    public void queueReplaced(Map<String, Object> previous, Map<String, Object> current, String... fields) {
        for (String field : fields) {
            Object old = previous.get(field);
            if (old != null && !Objects.equals(old, current.get(field))) {
                db.update("INSERT INTO media_cleanup(path) VALUES (?) ON CONFLICT DO NOTHING", old);
            }
        }
    }

    public void lock() {
        db.queryForList("SELECT pg_advisory_xact_lock(hashtext(?))", "media");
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

    private static String assetId(String path) {
        return path.substring(path.lastIndexOf('/') + 1).split("[.]")[0];
    }

    // Both legacy photo URLs and current general URLs may resolve to the same file.
    private boolean referenced(String id) {
        return Boolean.TRUE.equals(db.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM movies WHERE position(? in concat_ws(' ',poster,backdrop,thumbnail)) > 0)
                OR EXISTS(SELECT 1 FROM ads WHERE position(? in banner) > 0)
                OR EXISTS(SELECT 1 FROM genres WHERE position(? in image) > 0)
                OR EXISTS(SELECT 1 FROM users WHERE position(? in concat_ws(' ',profile->>'avatarUrl',profile->>'coverUrl')) > 0)
                """, Boolean.class, id, id, id, id));
    }

    @Scheduled(initialDelay = 15000, fixedDelay = 600000)
    public void indexExistingImages() {
        for (String path : db.queryForList("""
                SELECT DISTINCT path FROM (
                    SELECT unnest(ARRAY[poster,backdrop,thumbnail]) AS path FROM movies
                    UNION SELECT banner FROM ads
                    UNION SELECT image FROM genres
                    UNION SELECT profile->>'avatarUrl' FROM users
                    UNION SELECT profile->>'coverUrl' FROM users
                ) refs WHERE path LIKE '/media/%'
                AND NOT EXISTS (SELECT 1 FROM media_assets a WHERE a.path=refs.path)
                LIMIT 100
                """, String.class)) {
            if (path.matches("/media/(images/[a-z]+/" + MEDIA_ID + "|photos/" + MEDIA_ID + "[.](png|jpg|webp))"))
                indexImage(path);
        }
    }

    private boolean indexImage(String path) {
        var response = media("HEAD", path);
        if (response.statusCode() != 200) return false;
        var headers = response.headers();
        db.update("""
                INSERT INTO media_assets(id,path,content_type,decoded_bytes,etag)
                VALUES (?::uuid,?,?,?,?) ON CONFLICT (id) DO NOTHING
                """, assetId(path), path, headers.firstValue("Content-Type").orElseThrow(),
                headers.firstValueAsLong("Content-Length").orElseThrow(), headers.firstValue("ETag").orElseThrow());
        return true;
    }

    @Override
    public String asset(String value, String category) {
        value = value == null || value.isBlank() ? null : value.strip();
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
        if (!indexImage(value)) throw bad("Image does not exist");
        return value;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
