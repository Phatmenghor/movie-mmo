package com.movie;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Dailymotion, Rumble and PeerTube: provider configuration, per-movie sources, health and playback events. */
@RestController
@RequestMapping("/api")
class Video {
    static final List<String> CODES = List.of("DAILYMOTION", "RUMBLE", "PEERTUBE");
    private static final Pattern DAILYMOTION_ID = Pattern.compile("[A-Za-z0-9]{5,12}");
    private static final Pattern RUMBLE_ID = Pattern.compile("v[a-z0-9]{3,12}");
    private static final Pattern PEERTUBE_ID = Pattern.compile("[A-Za-z0-9-]{8,40}");
    private static final Set<String> EVENTS = Set.of("ready", "playing", "error", "failover", "unavailable");

    private final JdbcTemplate db;
    private final ObjectMapper mapper;
    private final String envOrigins;
    private final String dailymotionClientId;
    private final String dailymotionClientSecret;
    private final String dailymotionPlayerId;
    private final int readinessTimeoutMs;
    private final int maxRetries;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final Map<String, Integer> eventRate = new ConcurrentHashMap<>();

    Video(JdbcTemplate db, ObjectMapper mapper,
          @Value("${PEERTUBE_INSTANCE_URL:}") String peertubeInstance,
          @Value("${PEERTUBE_ALLOWED_ORIGINS:}") String peertubeOrigins,
          @Value("${DAILYMOTION_CLIENT_ID:}") String dailymotionClientId,
          @Value("${DAILYMOTION_CLIENT_SECRET:}") String dailymotionClientSecret,
          @Value("${DAILYMOTION_PLAYER_ID:}") String dailymotionPlayerId,
          @Value("${PLAYBACK_READINESS_TIMEOUT_MS:15000}") int readinessTimeoutMs,
          @Value("${PLAYBACK_MAX_RETRIES:1}") int maxRetries) {
        this.db = db;
        this.mapper = mapper;
        this.envOrigins = peertubeInstance + "," + peertubeOrigins;
        this.dailymotionClientId = dailymotionClientId;
        this.dailymotionClientSecret = dailymotionClientSecret;
        this.dailymotionPlayerId = dailymotionPlayerId != null && dailymotionPlayerId.matches("[A-Za-z0-9]{3,40}") ? dailymotionPlayerId : "";
        this.readinessTimeoutMs = Math.max(2000, Math.min(120000, readinessTimeoutMs));
        this.maxRetries = Math.max(0, Math.min(5, maxRetries));
    }

    record Parsed(String provider, String externalId, String embedUrl, String sourceUrl) {}
    record ProviderUpdate(Boolean enabled, Integer priority, String display_name, Boolean manual_upload_enabled,
                          List<String> allowed_origins) {}
    record SourceInput(String provider, String url, String display_name, Integer priority, Boolean enabled) {}
    record Validate(String provider, String url, Boolean check) {}
    record PlaybackEvent(Long movie_id, Long source_id, String event_type, String error_code) {}
    record Probe(boolean up, String code) {}

    // ---------- URL parsing (pure, unit-tested) ----------

    static Parsed parse(String provider, String input, Set<String> peertubeOrigins) {
        String value = input == null ? "" : input.strip();
        if (value.isEmpty() || value.length() > 2048) throw bad("Enter a video URL or ID");
        if (value.contains("<") || value.contains(">") || value.chars().anyMatch(Character::isWhitespace)) {
            throw bad("Paste only the video URL or ID, not embed HTML");
        }
        return switch (provider == null ? "" : provider) {
            case "DAILYMOTION" -> dailymotion(value);
            case "RUMBLE" -> rumble(value);
            case "PEERTUBE" -> peertube(value, peertubeOrigins);
            default -> throw bad("Unsupported video provider");
        };
    }

    static Parsed dailymotion(String value) {
        String id = null;
        if (DAILYMOTION_ID.matcher(value).matches()) id = value;
        else {
            URI uri = https(value);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (host.equals("dai.ly") && path.matches("/[A-Za-z0-9]{5,12}")) id = path.substring(1);
            else if (host.equals("dailymotion.com") || host.equals("www.dailymotion.com")) {
                Matcher match = Pattern.compile("^/(?:embed/)?video/([A-Za-z0-9]{5,12})(?:_[^/]*)?/?$").matcher(path);
                if (match.matches()) id = match.group(1);
            } else if (host.equals("geo.dailymotion.com") && path.equals("/player.html")) {
                String candidate = queryParam(uri, "video");
                if (candidate != null && DAILYMOTION_ID.matcher(candidate).matches()) id = candidate;
            }
        }
        if (id == null) throw bad("Enter a Dailymotion video URL or ID");
        return new Parsed("DAILYMOTION", id, "https://www.dailymotion.com/embed/video/" + id, "https://www.dailymotion.com/video/" + id);
    }

    static Parsed rumble(String value) {
        String id = null;
        if (RUMBLE_ID.matcher(value).matches()) id = value;
        else {
            URI uri = https(value);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (host.equals("rumble.com") || host.equals("www.rumble.com")) {
                Matcher match = Pattern.compile("^/embed/(v[a-z0-9]{3,12})/?$").matcher(path);
                if (match.matches()) id = match.group(1);
                else if (path.matches("^/v[a-z0-9]+-.*\\.html$")) {
                    throw bad("Use the Rumble embed URL (Share → Embed → the rumble.com/embed/… link), not the page URL");
                }
            }
        }
        if (id == null) throw bad("Enter a Rumble embed URL or embed ID");
        return new Parsed("RUMBLE", id, "https://rumble.com/embed/" + id + "/", "https://rumble.com/embed/" + id + "/");
    }

    static Parsed peertube(String value, Set<String> origins) {
        URI uri = https(value);
        String origin = origin(uri);
        if (!origins.contains(origin)) throw bad("This PeerTube instance is not approved. Add " + origin + " in Provider settings first");
        Matcher match = Pattern.compile("^/(?:w|videos/watch|videos/embed)/([A-Za-z0-9-]{8,40})/?$").matcher(uri.getPath() == null ? "" : uri.getPath());
        if (!match.matches() || !PEERTUBE_ID.matcher(match.group(1)).matches()) throw bad("Enter a PeerTube video URL (…/w/ID or …/videos/watch/ID)");
        String id = match.group(1);
        return new Parsed("PEERTUBE", id, origin + "/videos/embed/" + id, origin + "/w/" + id);
    }

    static String origin(URI uri) {
        int port = uri.getPort();
        return "https://" + uri.getHost().toLowerCase(Locale.ROOT) + (port != -1 && port != 443 ? ":" + port : "");
    }

    /** Validates and normalizes an approved PeerTube origin: https, public DNS-style hostname, no path, no credentials. */
    static String normalizeOrigin(String value) {
        URI uri = https(value == null ? "" : value.strip());
        if (uri.getRawQuery() != null || uri.getRawFragment() != null || !(uri.getPath() == null || uri.getPath().isEmpty() || uri.getPath().equals("/"))) {
            throw bad("Use only the instance origin, for example https://peertube.example.org");
        }
        return origin(uri);
    }

    static URI https(String value) {
        try {
            var uri = URI.create(value);
            if (value.length() <= 2048 && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                    && publicHostname(uri.getHost())) return uri;
        } catch (IllegalArgumentException ignored) {
            // handled below
        }
        throw bad("Enter a valid HTTPS URL with a public hostname");
    }

    static boolean publicHostname(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        if (h.contains(":") || h.startsWith("[") || h.matches("[0-9.]+") || !h.contains(".") || h.equals("localhost")) return false;
        return !(h.endsWith(".local") || h.endsWith(".localhost") || h.endsWith(".internal") || h.endsWith(".lan") || h.endsWith(".home"));
    }

    static boolean privateAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) return true;
        byte[] b = address.getAddress();
        if (b.length == 4) {
            int first = b[0] & 0xff;
            return first == 0 || first >= 240 || (first == 100 && (b[1] & 0xc0) == 64);
        }
        return (b[0] & 0xfe) == 0xfc;
    }

    private static String queryParam(URI uri, String name) {
        if (uri.getRawQuery() == null) return null;
        for (String part : uri.getRawQuery().split("&")) {
            if (part.startsWith(name + "=")) return part.substring(name.length() + 1);
        }
        return null;
    }

    // ---------- providers ----------

    private static final String PROVIDERS = """
            SELECT p.id, p.provider_code, p.display_name, p.enabled, p.priority, p.configuration::text AS configuration,
            p.manual_upload_enabled, p.auto_upload_available, p.connection_status, p.last_verified_at,
            COALESCE(h.health_status,'UNKNOWN') AS health_status, COALESCE(h.failure_count,0) AS failure_count,
            h.last_error_code, h.last_checked_at
            FROM video_providers p LEFT JOIN video_provider_health h ON h.provider_id=p.id""";

    private Set<String> approvedOrigins() {
        var origins = new LinkedHashSet<String>();
        for (String value : (envOrigins + "," + db.queryForObject(
                "SELECT COALESCE((SELECT string_agg(o, ',') FROM video_providers p, jsonb_array_elements_text(p.configuration->'allowed_origins') o WHERE p.provider_code='PEERTUBE'),'')",
                String.class)).split(",")) {
            if (value.isBlank()) continue;
            try { origins.add(normalizeOrigin(value)); } catch (ResponseStatusException ignored) { /* skip invalid configured value */ }
        }
        return origins;
    }

    private Map<String, Object> present(Map<String, Object> row) {
        var out = new LinkedHashMap<String, Object>(row);
        String code = (String) row.get("provider_code");
        try {
            JsonNode config = mapper.readTree((String) row.get("configuration"));
            out.remove("configuration");
            if (code.equals("PEERTUBE")) {
                var origins = new ArrayList<>(approvedOrigins());
                out.put("allowed_origins", origins);
            }
            out.put("config_keys", config.size());
        } catch (IOException exception) {
            out.remove("configuration");
        }
        boolean account = code.equals("DAILYMOTION") && !dailymotionClientId.isBlank() && !dailymotionClientSecret.isBlank();
        out.put("account_configured", account);
        out.put("upload_quota", null);
        var capabilities = new LinkedHashMap<String, Object>();
        capabilities.put("url_validation", true);
        capabilities.put("official_embed", true);
        capabilities.put("manual_upload", true);
        capabilities.put("api_upload", false);
        capabilities.put("remote_verification", true);
        capabilities.put("player_events", switch (code) { case "PEERTUBE" -> "embed_api"; case "DAILYMOTION" -> "iframe_postmessage_unverified"; default -> "none"; });
        capabilities.put("seek_resume", code.equals("PEERTUBE"));
        out.put("capabilities", capabilities);
        return out;
    }

    @GetMapping("/admin/providers")
    List<Map<String, Object>> providers() {
        return db.queryForList(PROVIDERS + " ORDER BY p.priority, p.id").stream().map(this::present).toList();
    }

    @GetMapping("/admin/providers/health")
    List<Map<String, Object>> health() {
        return db.queryForList("""
                SELECT p.id AS provider_id, p.provider_code, p.enabled, COALESCE(h.health_status,'UNKNOWN') AS health_status,
                COALESCE(h.failure_count,0) AS failure_count, h.last_error_code, h.last_checked_at,
                (SELECT count(*) FROM movie_video_sources s WHERE s.provider_id=p.id) AS sources,
                (SELECT count(*) FROM movie_video_sources s WHERE s.provider_id=p.id AND s.status='BROKEN') AS broken_sources
                FROM video_providers p LEFT JOIN video_provider_health h ON h.provider_id=p.id ORDER BY p.priority, p.id""");
    }

    @PutMapping("/admin/providers/{id}")
    @Transactional
    Map<String, Object> updateProvider(@PathVariable long id, @RequestBody ProviderUpdate update) {
        var current = one(PROVIDERS + " WHERE p.id=?", id);
        String code = (String) current.get("provider_code");
        if (update.priority() != null && (update.priority() < 1 || update.priority() > 1000)) throw bad("Priority must be between 1 and 1000");
        String name = update.display_name() == null ? null : update.display_name().strip();
        if (name != null && (name.isEmpty() || name.length() > 50)) throw bad("Display name must be 1 to 50 characters");
        if (update.allowed_origins() != null && !code.equals("PEERTUBE")) throw bad("Only PeerTube has approved origins");
        String config = null;
        if (update.allowed_origins() != null) {
            if (update.allowed_origins().size() > 20) throw bad("At most 20 approved origins");
            var normalized = new LinkedHashSet<String>();
            for (String origin : update.allowed_origins()) normalized.add(normalizeOrigin(origin));
            try {
                config = mapper.writeValueAsString(Map.of("allowed_origins", normalized));
            } catch (IOException exception) {
                throw bad("Invalid origins");
            }
        }
        db.update("""
                UPDATE video_providers SET enabled=COALESCE(?,enabled), priority=COALESCE(?,priority), display_name=COALESCE(?,display_name),
                manual_upload_enabled=COALESCE(?,manual_upload_enabled), configuration=COALESCE(?::jsonb,configuration), updated_at=now()
                WHERE id=?""", update.enabled(), update.priority(), name, update.manual_upload_enabled(), config, id);
        return present(one(PROVIDERS + " WHERE p.id=?", id));
    }

    @PostMapping("/admin/providers/{id}/test")
    Map<String, Object> testProvider(@PathVariable long id) {
        var row = one(PROVIDERS + " WHERE p.id=?", id);
        Probe probe = probe((String) row.get("provider_code"));
        recordHealth(id, probe);
        db.update("UPDATE video_providers SET connection_status=?, last_verified_at=now() WHERE id=?", probe.up() ? "OK" : "FAILED", id);
        var result = new LinkedHashMap<String, Object>();
        result.put("ok", probe.up());
        result.put("code", probe.code());
        result.put("provider", present(one(PROVIDERS + " WHERE p.id=?", id)));
        return result;
    }

    private Probe probe(String code) {
        try {
            switch (code) {
                case "DAILYMOTION" -> {
                    var response = send(URI.create("https://api.dailymotion.com/videos?limit=1"), false);
                    return new Probe(response.statusCode() == 200, "http_" + response.statusCode());
                }
                case "RUMBLE" -> {
                    var response = send(URI.create("https://rumble.com/"), false);
                    return new Probe(response.statusCode() < 500, "http_" + response.statusCode());
                }
                default -> {
                    var origins = approvedOrigins();
                    if (origins.isEmpty()) return new Probe(false, "no_instance_configured");
                    String last = "unreachable";
                    for (String origin : origins) {
                        var response = send(URI.create(origin + "/api/v1/config"), true);
                        if (response.statusCode() == 200) return new Probe(true, "http_200");
                        last = "http_" + response.statusCode();
                    }
                    return new Probe(false, last);
                }
            }
        } catch (ResponseStatusException exception) {
            return new Probe(false, "blocked_address");
        } catch (IOException exception) {
            return new Probe(false, "unreachable");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new Probe(false, "interrupted");
        }
    }

    private void recordHealth(long providerId, Probe probe) {
        if ("no_instance_configured".equals(probe.code())) {
            // Nothing to monitor yet: not an outage.
            db.update("""
                    INSERT INTO video_provider_health(provider_id,health_status,failure_count,last_error_code,last_checked_at,updated_at)
                    VALUES (?,'UNKNOWN',0,?,now(),now()) ON CONFLICT(provider_id) DO UPDATE SET health_status='UNKNOWN', failure_count=0,
                    last_error_code=EXCLUDED.last_error_code, last_checked_at=now(), updated_at=now()""", providerId, probe.code());
            return;
        }
        int previous = db.queryForObject("SELECT COALESCE((SELECT failure_count FROM video_provider_health WHERE provider_id=?),0)", Integer.class, providerId);
        int failures = probe.up() ? 0 : previous + 1;
        String status = probe.up() ? "UP" : failures >= 3 ? "DOWN" : "DEGRADED";
        db.update("""
                INSERT INTO video_provider_health(provider_id,health_status,failure_count,last_error_code,last_checked_at,updated_at)
                VALUES (?,?,?,?,now(),now()) ON CONFLICT(provider_id) DO UPDATE SET health_status=EXCLUDED.health_status,
                failure_count=EXCLUDED.failure_count, last_error_code=EXCLUDED.last_error_code, last_checked_at=now(), updated_at=now()""",
                providerId, status, failures, probe.up() ? null : probe.code());
    }

    /** Scheduled provider-level monitoring: one lightweight request per enabled provider per interval. */
    @Scheduled(fixedDelayString = "${PROVIDER_HEALTH_INTERVAL_MS:300000}", initialDelay = 20000)
    void checkHealth() {
        for (var row : db.queryForList("SELECT id, provider_code FROM video_providers WHERE enabled ORDER BY id")) {
            recordHealth(((Number) row.get("id")).longValue(), probe((String) row.get("provider_code")));
        }
    }

    @Scheduled(fixedRate = 60000)
    void clearEventRate() {
        eventRate.clear();
    }

    record Resp(int statusCode, String body) {}

    /** All outbound requests go to fixed provider hosts or to admin-approved PeerTube origins; redirects are never followed. */
    private Resp send(URI uri, boolean checkAddress) throws IOException, InterruptedException {
        if (checkAddress) {
            if (!"https".equals(uri.getScheme()) || !publicHostname(uri.getHost())) throw bad("Blocked address");
            try {
                for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                    if (privateAddress(address)) throw bad("Blocked address");
                }
            } catch (UnknownHostException exception) {
                throw new IOException("unresolved");
            }
        }
        var response = client.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(6)).header("Accept", "application/json")
                .header("User-Agent", "ShadowMovies-health/1.0").GET().build(), HttpResponse.BodyHandlers.ofInputStream());
        try (var in = response.body()) {
            return new Resp(response.statusCode(), new String(in.readNBytes(262144), java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    // ---------- source validation and CRUD ----------

    @PostMapping("/admin/sources/validate")
    Map<String, Object> validate(@RequestBody Validate request) {
        Parsed parsed = parse(request.provider(), request.url(), approvedOrigins());
        var result = new LinkedHashMap<String, Object>();
        result.put("valid", true);
        result.put("provider", parsed.provider());
        result.put("external_video_id", parsed.externalId());
        result.put("embed_url", embed(parsed.provider(), parsed.embedUrl(), parsed.externalId()));
        result.put("source_url", parsed.sourceUrl());
        if (Boolean.TRUE.equals(request.check())) result.putAll(remoteCheck(parsed));
        return result;
    }

    /** Best-effort remote check against the provider's public metadata endpoints. Never required to save. */
    private Map<String, Object> remoteCheck(Parsed parsed) {
        var out = new LinkedHashMap<String, Object>();
        try {
            switch (parsed.provider()) {
                case "DAILYMOTION" -> {
                    var response = send(URI.create("https://api.dailymotion.com/video/" + parsed.externalId() + "?fields=id,title,duration,allow_embed,status"), false);
                    if (response.statusCode() == 200) {
                        JsonNode node = mapper.readTree(response.body());
                        boolean embeddable = node.path("allow_embed").asBoolean(false) && "published".equals(node.path("status").asText());
                        out.put("verified", embeddable);
                        out.put("message", embeddable ? "Video found on Dailymotion" : "Video exists but is not published or embedding is disabled");
                        if (node.hasNonNull("duration")) out.put("duration_seconds", node.get("duration").asInt());
                        if (node.hasNonNull("title")) out.put("title", node.get("title").asText());
                    } else {
                        out.put("verified", false);
                        out.put("message", response.statusCode() == 404 ? "Dailymotion reports this video does not exist" : "Dailymotion returned HTTP " + response.statusCode());
                    }
                }
                case "PEERTUBE" -> {
                    String origin = parsed.embedUrl().substring(0, parsed.embedUrl().indexOf("/videos/embed/"));
                    var response = send(URI.create(origin + "/api/v1/videos/" + parsed.externalId()), true);
                    if (response.statusCode() == 200) {
                        JsonNode node = mapper.readTree(response.body());
                        out.put("verified", true);
                        out.put("message", "Video found on the PeerTube instance");
                        if (node.hasNonNull("duration")) out.put("duration_seconds", node.get("duration").asInt());
                        if (node.hasNonNull("name")) out.put("title", node.get("name").asText());
                    } else {
                        out.put("verified", false);
                        out.put("message", "PeerTube instance returned HTTP " + response.statusCode());
                    }
                }
                default -> {
                    out.put("verified", null);
                    out.put("message", "Rumble has no verified public metadata API; check the preview manually");
                }
            }
        } catch (IOException | ResponseStatusException exception) {
            out.put("verified", null);
            out.put("message", "Provider could not be reached for verification");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            out.put("verified", null);
            out.put("message", "Verification interrupted");
        }
        return out;
    }

    private static final String SOURCES = """
            SELECT s.id, s.movie_id, p.provider_code AS provider, s.provider_id, s.external_video_id, s.source_url, s.embed_url,
            s.display_name, s.priority, s.enabled, s.status, s.duration_seconds, s.last_checked_at, s.last_success_at
            FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id""";

    /**
     * Dailymotion's current embeds need a Player ID created in the owner's Dailymotion account; without one the
     * legacy embed URL (which Dailymotion redirects to its player endpoint) is used and may be refused.
     */
    private String embed(String provider, String stored, String externalId) {
        if ("DAILYMOTION".equals(provider) && !dailymotionPlayerId.isEmpty()) {
            return "https://geo.dailymotion.com/player/" + dailymotionPlayerId + ".html?video=" + externalId;
        }
        return stored;
    }

    private List<Map<String, Object>> withEmbeds(List<Map<String, Object>> rows) {
        var out = new ArrayList<Map<String, Object>>();
        for (var row : rows) {
            var copy = new LinkedHashMap<>(row);
            copy.put("embed_url", embed((String) row.get("provider"), (String) row.get("embed_url"), (String) row.get("external_video_id")));
            out.add(copy);
        }
        return out;
    }

    @GetMapping("/admin/movies/{id}/sources")
    List<Map<String, Object>> adminSources(@PathVariable long id) {
        one("SELECT id FROM movies WHERE id=?", id);
        return withEmbeds(db.queryForList(SOURCES + " WHERE s.movie_id=? ORDER BY s.priority, s.id", id));
    }

    @PostMapping("/admin/movies/{id}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    Map<String, Object> addSource(@PathVariable long id, @RequestBody SourceInput input) {
        one("SELECT id FROM movies WHERE id=?", id);
        Parsed parsed = parse(input.provider(), input.url(), approvedOrigins());
        var provider = one("SELECT id, priority, display_name FROM video_providers WHERE provider_code=?", parsed.provider());
        if (!db.queryForList("SELECT 1 FROM movie_video_sources WHERE movie_id=? AND embed_url=?", id, parsed.embedUrl()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This video source is already added to the movie");
        }
        int priority = input.priority() == null ? ((Number) provider.get("priority")).intValue() : input.priority();
        if (priority < 1 || priority > 1000) throw bad("Priority must be between 1 and 1000");
        String name = input.display_name() == null || input.display_name().isBlank() ? provider.get("display_name").toString() : input.display_name().strip();
        if (name.length() > 80) throw bad("Display name is too long");
        long created = db.queryForObject("""
                INSERT INTO movie_video_sources(movie_id,provider_id,external_video_id,source_url,embed_url,display_name,priority,enabled)
                VALUES (?,?,?,?,?,?,?,?) RETURNING id""", Long.class, id, provider.get("id"), parsed.externalId(), parsed.sourceUrl(),
                parsed.embedUrl(), name, priority, input.enabled() == null || input.enabled());
        return one(SOURCES + " WHERE s.id=?", created);
    }

    @PutMapping("/admin/movies/{id}/sources/{sourceId}")
    @Transactional
    Map<String, Object> updateSource(@PathVariable long id, @PathVariable long sourceId, @RequestBody SourceInput input) {
        one("SELECT id FROM movie_video_sources WHERE id=? AND movie_id=?", sourceId, id);
        if (input.priority() != null && (input.priority() < 1 || input.priority() > 1000)) throw bad("Priority must be between 1 and 1000");
        String name = input.display_name() == null ? null : input.display_name().strip();
        if (name != null && (name.isEmpty() || name.length() > 80)) throw bad("Display name must be 1 to 80 characters");
        db.update("UPDATE movie_video_sources SET display_name=COALESCE(?,display_name), priority=COALESCE(?,priority), enabled=COALESCE(?,enabled), updated_at=now() WHERE id=?",
                name, input.priority(), input.enabled(), sourceId);
        return one(SOURCES + " WHERE s.id=?", sourceId);
    }

    @PostMapping("/admin/movies/{id}/sources/{sourceId}/verify")
    Map<String, Object> verifySource(@PathVariable long id, @PathVariable long sourceId) {
        var source = one(SOURCES + " WHERE s.id=? AND s.movie_id=?", sourceId, id);
        Parsed parsed = parse((String) source.get("provider"), (String) source.get("source_url"), approvedOrigins());
        var check = remoteCheck(parsed);
        Object verified = check.get("verified");
        db.update("UPDATE movie_video_sources SET last_checked_at=now(), status=CASE WHEN ?::text='true' THEN 'ACTIVE' WHEN ?::text='false' THEN 'BROKEN' ELSE status END, duration_seconds=COALESCE(?,duration_seconds) WHERE id=?",
                String.valueOf(verified), String.valueOf(verified), check.get("duration_seconds"), sourceId);
        var result = new LinkedHashMap<String, Object>(check);
        result.put("source", one(SOURCES + " WHERE s.id=?", sourceId));
        return result;
    }

    @DeleteMapping("/admin/movies/{id}/sources/{sourceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSource(@PathVariable long id, @PathVariable long sourceId) {
        if (db.update("DELETE FROM movie_video_sources WHERE id=? AND movie_id=?", sourceId, id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        }
    }

    // ---------- public ----------

    @GetMapping("/movies/{id}/sources")
    Map<String, Object> publicSources(@PathVariable long id) {
        one("SELECT id FROM movies WHERE id=? AND published", id);
        var sources = withEmbeds(db.queryForList("""
                SELECT s.id, p.provider_code AS provider, s.display_name, s.embed_url, s.external_video_id, s.priority, s.duration_seconds,
                COALESCE(h.health_status,'UNKNOWN') AS health
                FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id
                LEFT JOIN video_provider_health h ON h.provider_id=p.id
                WHERE s.movie_id=? AND s.enabled AND p.enabled AND s.status<>'BROKEN'
                ORDER BY (COALESCE(h.health_status,'UNKNOWN')='DOWN'), s.priority, p.priority, s.id""", id));
        return Map.of("config", Map.of("readinessTimeoutMs", readinessTimeoutMs, "maxRetries", maxRetries), "sources", sources);
    }

    @PostMapping("/playback/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void playbackEvent(@RequestBody PlaybackEvent event, HttpServletRequest request) {
        if (eventRate.merge(request.getRemoteAddr(), 1, Integer::sum) > 120) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Slow down");
        if (event.movie_id() == null || event.event_type() == null || !EVENTS.contains(event.event_type())
                || (event.error_code() != null && !event.error_code().matches("[a-z_]{1,40}"))) throw bad("Invalid playback event");
        int stored = db.update("""
                INSERT INTO video_playback_events(movie_id,source_id,event_type,error_code)
                SELECT m.id, s.id, ?, ? FROM movies m LEFT JOIN movie_video_sources s ON s.id=? AND s.movie_id=m.id WHERE m.id=? AND m.published""",
                event.event_type(), event.error_code(), event.source_id(), event.movie_id());
        if (stored == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        if (event.source_id() != null && (event.event_type().equals("ready") || event.event_type().equals("playing"))) {
            db.update("UPDATE movie_video_sources SET last_success_at=now(), status=CASE WHEN status='BROKEN' THEN 'UNVERIFIED' ELSE status END WHERE id=? AND movie_id=?",
                    event.source_id(), event.movie_id());
        }
    }

    @Scheduled(cron = "0 17 3 * * *")
    void prunePlaybackEvents() {
        db.update("DELETE FROM video_playback_events WHERE created_at < now() - interval '30 days'");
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
