package com.movie.features.video.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.video.dto.Parsed;
import com.movie.features.video.dto.request.PlaybackEvent;
import com.movie.features.video.dto.request.ProviderUpdate;
import com.movie.features.video.dto.request.SourceInput;
import com.movie.features.video.dto.request.SourceUpdate;
import com.movie.features.video.dto.request.Validate;
import com.movie.features.video.dto.response.Capabilities;
import com.movie.features.video.dto.response.PlaybackConfig;
import com.movie.features.video.dto.response.PlaybackResponse;
import com.movie.features.video.dto.response.ProviderHealthResponse;
import com.movie.features.video.dto.response.ProviderResponse;
import com.movie.features.video.dto.response.ProviderTestResponse;
import com.movie.features.video.dto.response.SourceResponse;
import com.movie.features.video.dto.response.SourceVerificationResponse;
import com.movie.features.video.dto.response.ValidationResponse;
import com.movie.features.video.mapper.VideoMapper;
import com.movie.features.video.repository.VideoQueries;
import com.movie.features.video.repository.VideoRepository;
import com.movie.features.video.service.VideoService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

/**
 * Dailymotion, Rumble and PeerTube: provider configuration, per-movie sources, health and playback
 * events.
 */
@org.springframework.stereotype.Service
public class VideoServiceImpl implements VideoService {
    private final com.movie.features.catalog.service.PublicCache cache;
    static final List<String> CODES = List.of("DAILYMOTION", "RUMBLE", "PEERTUBE");
    private static final Pattern DAILYMOTION_ID = Pattern.compile("[A-Za-z0-9]{5,12}");
    private static final Pattern RUMBLE_ID = Pattern.compile("v[a-z0-9]{3,12}");
    private static final Pattern PEERTUBE_ID = Pattern.compile("[A-Za-z0-9-]{8,40}");
    private static final Set<String> EVENTS =
            Set.of("ready", "playing", "error", "failover", "unavailable");

    private final VideoQueries queries;
    private final VideoRepository repository;
    private final com.movie.features.video.service.ProviderUploadService uploads;
    private final ObjectMapper mapper;
    private final VideoMapper videoMapper;
    private final String envOrigins;
    private final String dailymotionClientId;
    private final String dailymotionClientSecret;
    private final String dailymotionPlayerId;
    private final int readinessTimeoutMs;
    private final int maxRetries;
    private final HttpClient client =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(4))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
    private final Map<String, Integer> eventRate = new ConcurrentHashMap<>();

    public VideoServiceImpl(
            VideoQueries queries,
            VideoRepository repository,
            com.movie.features.video.service.ProviderUploadService uploads,
            ObjectMapper mapper,
            VideoMapper videoMapper,
            com.movie.features.catalog.service.PublicCache cache,
            @Value("${PEERTUBE_INSTANCE_URL:}") String peertubeInstance,
            @Value("${PEERTUBE_ALLOWED_ORIGINS:}") String peertubeOrigins,
            @Value("${DAILYMOTION_CLIENT_ID:}") String dailymotionClientId,
            @Value("${DAILYMOTION_CLIENT_SECRET:}") String dailymotionClientSecret,
            @Value("${DAILYMOTION_PLAYER_ID:}") String dailymotionPlayerId,
            @Value("${PLAYBACK_READINESS_TIMEOUT_MS:15000}") int readinessTimeoutMs,
            @Value("${PLAYBACK_MAX_RETRIES:1}") int maxRetries) {
        this.queries = queries;
        this.repository = repository;
        this.uploads = uploads;
        this.cache = cache;
        this.mapper = mapper;
        this.videoMapper = videoMapper;
        this.envOrigins = peertubeInstance + "," + peertubeOrigins;
        this.dailymotionClientId = dailymotionClientId;
        this.dailymotionClientSecret = dailymotionClientSecret;
        this.dailymotionPlayerId =
                dailymotionPlayerId != null && dailymotionPlayerId.matches("[A-Za-z0-9]{3,40}")
                        ? dailymotionPlayerId
                        : "";
        this.readinessTimeoutMs = Math.max(2000, Math.min(120000, readinessTimeoutMs));
        this.maxRetries = Math.max(0, Math.min(5, maxRetries));
    }

    @lombok.Value
    static class Probe {
        boolean up;
        String code;
    }

    // ---------- URL parsing (pure, unit-tested) ----------

    public static Parsed parse(String provider, String input, Set<String> peertubeOrigins) {
        String value = input == null ? "" : input.strip();
        if (value.isEmpty() || value.length() > 2048) throw bad("Enter a video URL or ID");
        if (value.contains("<")
                || value.contains(">")
                || value.chars().anyMatch(Character::isWhitespace)) {
            throw bad("Paste only the video URL or ID, not embed HTML");
        }
        return switch (provider == null ? "" : provider) {
            case "DAILYMOTION" -> dailymotion(value);
            case "RUMBLE" -> rumble(value);
            case "PEERTUBE" -> peertube(value, peertubeOrigins);
            default -> throw bad("Unsupported video provider");
        };
    }

    public static Parsed dailymotion(String value) {
        String id = null;
        if (DAILYMOTION_ID.matcher(value).matches()) id = value;
        else {
            URI uri = https(value);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (host.equals("dai.ly") && path.matches("/[A-Za-z0-9]{5,12}")) id = path.substring(1);
            else if (host.equals("dailymotion.com") || host.equals("www.dailymotion.com")) {
                Matcher match =
                        Pattern.compile("^/(?:embed/)?video/([A-Za-z0-9]{5,12})(?:_[^/]*)?/?$")
                                .matcher(path);
                if (match.matches()) id = match.group(1);
            } else if (host.equals("geo.dailymotion.com") && path.equals("/player.html")) {
                String candidate = queryParam(uri, "video");
                if (candidate != null && DAILYMOTION_ID.matcher(candidate).matches())
                    id = candidate;
            }
        }
        if (id == null) throw bad("Enter a Dailymotion video URL or ID");
        return new Parsed(
                "DAILYMOTION",
                id,
                "https://www.dailymotion.com/embed/video/" + id,
                "https://www.dailymotion.com/video/" + id);
    }

    public static Parsed rumble(String value) {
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
                    throw bad(
                            "Use the Rumble embed URL (Share → Embed → the rumble.com/embed/…"
                                    + " link), not the page URL");
                }
            }
        }
        if (id == null) throw bad("Enter a Rumble embed URL or embed ID");
        return new Parsed(
                "RUMBLE",
                id,
                "https://rumble.com/embed/" + id + "/",
                "https://rumble.com/embed/" + id + "/");
    }

    public static Parsed peertube(String value, Set<String> origins) {
        URI uri = https(value);
        String origin = origin(uri);
        if (!origins.contains(origin))
            throw bad(
                    "This PeerTube instance is not approved. Add "
                            + origin
                            + " in Provider settings first");
        Matcher match =
                Pattern.compile("^/(?:w|videos/watch|videos/embed)/([A-Za-z0-9-]{8,40})/?$")
                        .matcher(uri.getPath() == null ? "" : uri.getPath());
        if (!match.matches() || !PEERTUBE_ID.matcher(match.group(1)).matches())
            throw bad("Enter a PeerTube video URL (…/w/ID or …/videos/watch/ID)");
        String id = match.group(1);
        return new Parsed("PEERTUBE", id, origin + "/videos/embed/" + id, origin + "/w/" + id);
    }

    public static String origin(URI uri) {
        int port = uri.getPort();
        return "https://"
                + uri.getHost().toLowerCase(Locale.ROOT)
                + (port != -1 && port != 443 ? ":" + port : "");
    }

    /**
     * Validates and normalizes an approved PeerTube origin: https, public DNS-style hostname, no
     * path, no credentials.
     */
    public static String normalizeOrigin(String value) {
        URI uri = https(value == null ? "" : value.strip());
        if (uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || !(uri.getPath() == null
                        || uri.getPath().isEmpty()
                        || uri.getPath().equals("/"))) {
            throw bad("Use only the instance origin, for example https://peertube.example.org");
        }
        return origin(uri);
    }

    public static URI https(String value) {
        try {
            var uri = URI.create(value);
            if (value.length() <= 2048
                    && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && publicHostname(uri.getHost())) return uri;
        } catch (IllegalArgumentException ignored) {
            // handled below
        }
        throw bad("Enter a valid HTTPS URL with a public hostname");
    }

    public static boolean publicHostname(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        if (h.contains(":")
                || h.startsWith("[")
                || h.matches("[0-9.]+")
                || !h.contains(".")
                || h.equals("localhost")) return false;
        return !(h.endsWith(".local")
                || h.endsWith(".localhost")
                || h.endsWith(".internal")
                || h.endsWith(".lan")
                || h.endsWith(".home"));
    }

    public static boolean privateAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) return true;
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

    private Set<String> approvedOrigins() {
        var origins = new LinkedHashSet<String>();
        for (String value : (envOrigins + "," + queries.approvedOrigins()).split(",")) {
            if (value.isBlank()) continue;
            try {
                origins.add(normalizeOrigin(value));
            } catch (ResponseStatusException ignored) {
                /* skip invalid configured value */
            }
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
        boolean account =
                code.equals("DAILYMOTION")
                        && !dailymotionClientId.isBlank()
                        && !dailymotionClientSecret.isBlank();
        out.put("account_configured", account);
        out.put("upload_quota", null);
        boolean apiUpload = uploads.configured(code);
        out.put("auto_upload_available", apiUpload);
        if (code.equals("PEERTUBE")) out.put("account_configured", apiUpload);
        String playerEvents =
                switch (code) {
                    case "PEERTUBE" -> "embed_api";
                    case "DAILYMOTION" -> "iframe_postmessage_unverified";
                    default -> "none";
                };
        out.put(
                "capabilities",
                new Capabilities(
                        true, true, true, apiUpload, true, playerEvents, code.equals("PEERTUBE")));
        return out;
    }

    private ProviderResponse providerResponse(Map<String, Object> row) {
        return videoMapper.provider(present(row));
    }

    private SourceResponse sourceResponse(Map<String, Object> row) {
        return videoMapper.source(row);
    }

    @Override
    public List<ProviderResponse> providers() {
        return repository.providers().stream().map(this::providerResponse).toList();
    }

    @Override
    public List<ProviderHealthResponse> health() {
        return queries.health().stream().map(videoMapper::health).toList();
    }

    @Transactional
    @Override
    public ProviderResponse updateProvider(long id, ProviderUpdate update) {
        var current = repository.provider(id);
        String code = (String) current.get("provider_code");
        if (update.getPriority() != null
                && (update.getPriority() < 1 || update.getPriority() > 1000))
            throw bad("Priority must be between 1 and 1000");
        String name = update.getDisplay_name() == null ? null : update.getDisplay_name().strip();
        if (name != null && (name.isEmpty() || name.length() > 50))
            throw bad("Display name must be 1 to 50 characters");
        if (update.getAllowed_origins() != null && !code.equals("PEERTUBE"))
            throw bad("Only PeerTube has approved origins");
        String config = null;
        if (update.getAllowed_origins() != null) {
            if (update.getAllowed_origins().size() > 20) throw bad("At most 20 approved origins");
            var normalized = new LinkedHashSet<String>();
            for (String origin : update.getAllowed_origins())
                normalized.add(normalizeOrigin(origin));
            try {
                config = mapper.writeValueAsString(Map.of("allowed_origins", normalized));
            } catch (IOException exception) {
                throw bad("Invalid origins");
            }
        }
        queries.updateProvider(
                id,
                update.getEnabled(),
                update.getPriority(),
                name,
                update.getManual_upload_enabled(),
                config);
        return providerResponse(repository.provider(id));
    }

    @Override
    public ProviderTestResponse testProvider(long id) {
        var row = repository.provider(id);
        Probe probe = probe((String) row.get("provider_code"));
        recordHealth(id, probe);
        queries.updateConnection(id, probe.isUp() ? "OK" : "FAILED");
        return new ProviderTestResponse(
                probe.isUp(), probe.getCode(), providerResponse(repository.provider(id)));
    }

    private Probe probe(String code) {
        try {
            switch (code) {
                case "DAILYMOTION" -> {
                    var response =
                            send(URI.create("https://api.dailymotion.com/videos?limit=1"), false);
                    return new Probe(
                            response.getStatusCode() == 200, "http_" + response.getStatusCode());
                }
                case "RUMBLE" -> {
                    var response = send(URI.create("https://rumble.com/"), false);
                    return new Probe(
                            response.getStatusCode() < 500, "http_" + response.getStatusCode());
                }
                default -> {
                    var origins = approvedOrigins();
                    if (origins.isEmpty()) return new Probe(false, "no_instance_configured");
                    String last = "unreachable";
                    for (String origin : origins) {
                        var response = send(URI.create(origin + "/api/v1/config"), true);
                        if (response.getStatusCode() == 200) return new Probe(true, "http_200");
                        last = "http_" + response.getStatusCode();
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
        if ("no_instance_configured".equals(probe.getCode())) {
            // Nothing to monitor yet: not an outage.
            queries.saveHealth(providerId, "UNKNOWN", 0, probe.getCode());
            return;
        }
        int failures = probe.isUp() ? 0 : queries.failureCount(providerId) + 1;
        String status = probe.isUp() ? "UP" : failures >= 3 ? "DOWN" : "DEGRADED";
        queries.saveHealth(providerId, status, failures, probe.isUp() ? null : probe.getCode());
    }

    /**
     * Scheduled provider-level monitoring: one lightweight request per enabled provider per
     * interval.
     */
    @Scheduled(fixedDelayString = "${PROVIDER_HEALTH_INTERVAL_MS:300000}", initialDelay = 20000)
    void checkHealth() {
        for (var provider : repository.enabledProviders()) {
            recordHealth(provider.getId(), probe(provider.getProviderCode()));
        }
    }

    @Scheduled(fixedRate = 60000)
    void clearEventRate() {
        eventRate.clear();
    }

    @lombok.Value
    static class Resp {
        int statusCode;
        String body;
    }

    /**
     * All outbound requests go to fixed provider hosts or to admin-approved PeerTube origins;
     * redirects are never followed.
     */
    private Resp send(URI uri, boolean checkAddress) throws IOException, InterruptedException {
        if (checkAddress) {
            if (!"https".equals(uri.getScheme()) || !publicHostname(uri.getHost()))
                throw bad("Blocked address");
            try {
                for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                    if (privateAddress(address)) throw bad("Blocked address");
                }
            } catch (UnknownHostException exception) {
                throw new IOException("unresolved");
            }
        }
        var response =
                client.send(
                        HttpRequest.newBuilder(uri)
                                .timeout(Duration.ofSeconds(6))
                                .header("Accept", "application/json")
                                .header("User-Agent", "ShadowMovies-health/1.0")
                                .GET()
                                .build(),
                        HttpResponse.BodyHandlers.ofInputStream());
        try (var in = response.body()) {
            return new Resp(
                    response.statusCode(),
                    new String(in.readNBytes(262144), java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    // ---------- source validation and CRUD ----------

    @Override
    public ValidationResponse validate(Validate request) {
        Parsed parsed = parse(request.getProvider(), request.getUrl(), approvedOrigins());
        var result = new LinkedHashMap<String, Object>();
        result.put("valid", true);
        result.put("provider", parsed.getProvider());
        result.put("external_video_id", parsed.getExternalId());
        result.put(
                "embed_url",
                embed(parsed.getProvider(), parsed.getEmbedUrl(), parsed.getExternalId()));
        result.put("source_url", parsed.getSourceUrl());
        if (Boolean.TRUE.equals(request.getCheck())) result.putAll(remoteCheck(parsed));
        return videoMapper.validation(result);
    }

    /**
     * Best-effort remote check against the provider's public metadata endpoints. Never required to
     * save.
     */
    private Map<String, Object> remoteCheck(Parsed parsed) {
        var out = new LinkedHashMap<String, Object>();
        try {
            switch (parsed.getProvider()) {
                case "DAILYMOTION" -> {
                    var response =
                            send(
                                    URI.create(
                                            "https://api.dailymotion.com/video/"
                                                    + parsed.getExternalId()
                                                    + "?fields=id,title,duration,allow_embed,status"),
                                    false);
                    if (response.getStatusCode() == 200) {
                        JsonNode node = mapper.readTree(response.getBody());
                        boolean embeddable =
                                node.path("allow_embed").asBoolean(false)
                                        && "published".equals(node.path("status").asText());
                        out.put("verified", embeddable);
                        out.put(
                                "message",
                                embeddable
                                        ? "Video found on Dailymotion"
                                        : "Video exists but is not published or embedding is"
                                                + " disabled");
                        if (node.hasNonNull("duration"))
                            out.put("duration_seconds", node.get("duration").asInt());
                        if (node.hasNonNull("title")) out.put("title", node.get("title").asText());
                    } else {
                        out.put("verified", false);
                        out.put(
                                "message",
                                response.getStatusCode() == 404
                                        ? "Dailymotion reports this video does not exist"
                                        : "Dailymotion returned HTTP " + response.getStatusCode());
                    }
                }
                case "PEERTUBE" -> {
                    String origin =
                            parsed.getEmbedUrl()
                                    .substring(0, parsed.getEmbedUrl().indexOf("/videos/embed/"));
                    var response =
                            send(
                                    URI.create(origin + "/api/v1/videos/" + parsed.getExternalId()),
                                    true);
                    if (response.getStatusCode() == 200) {
                        JsonNode node = mapper.readTree(response.getBody());
                        out.put("verified", true);
                        out.put("message", "Video found on the PeerTube instance");
                        if (node.hasNonNull("duration"))
                            out.put("duration_seconds", node.get("duration").asInt());
                        if (node.hasNonNull("name")) out.put("title", node.get("name").asText());
                    } else {
                        out.put("verified", false);
                        out.put(
                                "message",
                                "PeerTube instance returned HTTP " + response.getStatusCode());
                    }
                }
                default -> {
                    out.put("verified", null);
                    out.put(
                            "message",
                            "Rumble has no verified public metadata API; check the preview"
                                    + " manually");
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

    /**
     * Dailymotion's current embeds need a Player ID created in the owner's Dailymotion account;
     * without one the legacy embed URL (which Dailymotion redirects to its player endpoint) is used
     * and may be refused.
     */
    private String embed(String provider, String stored, String externalId) {
        if ("DAILYMOTION".equals(provider) && !dailymotionPlayerId.isEmpty()) {
            return "https://geo.dailymotion.com/player/"
                    + dailymotionPlayerId
                    + ".html?video="
                    + externalId;
        }
        return stored;
    }

    private List<Map<String, Object>> withEmbeds(List<Map<String, Object>> rows) {
        var out = new ArrayList<Map<String, Object>>();
        for (var row : rows) {
            var copy = new LinkedHashMap<>(row);
            copy.put(
                    "embed_url",
                    embed(
                            (String) row.get("provider"),
                            (String) row.get("embed_url"),
                            (String) row.get("external_video_id")));
            out.add(copy);
        }
        return out;
    }

    @Override
    public List<SourceResponse> adminSources(long id) {
        if (!repository.movieExists(id)) throw missing();
        return withEmbeds(repository.movieSources(id)).stream().map(this::sourceResponse).toList();
    }

    @Transactional
    @Override
    public SourceResponse addSource(long id, SourceInput input) {
        if (!repository.movieExists(id)) throw missing();
        Parsed parsed = parse(input.getProvider(), input.getUrl(), approvedOrigins());
        var provider = repository.findProvider(parsed.getProvider());
        if (queries.sourceExists(id, parsed.getEmbedUrl())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This video source is already added to the movie");
        }
        int priority = input.getPriority() == null ? provider.getPriority() : input.getPriority();
        if (priority < 1 || priority > 1000) throw bad("Priority must be between 1 and 1000");
        String name =
                input.getDisplay_name() == null || input.getDisplay_name().isBlank()
                        ? provider.getDisplayName()
                        : input.getDisplay_name().strip();
        if (name.length() > 80) throw bad("Display name is too long");
        long created =
                queries.createSource(
                        id,
                        provider.getId(),
                        parsed.getExternalId(),
                        parsed.getSourceUrl(),
                        parsed.getEmbedUrl(),
                        name,
                        priority,
                        input.getEnabled() == null || input.getEnabled());
        return sourceResponse(repository.source(created));
    }

    @Transactional
    @Override
    public SourceResponse updateSource(long id, long sourceId, SourceUpdate input) {
        repository.source(id, sourceId);
        if (input.getPriority() != null && (input.getPriority() < 1 || input.getPriority() > 1000))
            throw bad("Priority must be between 1 and 1000");
        String name = input.getDisplay_name() == null ? null : input.getDisplay_name().strip();
        if (name != null && (name.isEmpty() || name.length() > 80))
            throw bad("Display name must be 1 to 80 characters");
        queries.updateSource(sourceId, name, input.getPriority(), input.getEnabled());
        return sourceResponse(repository.source(sourceId));
    }

    @Override
    public SourceVerificationResponse verifySource(long id, long sourceId) {
        var source = repository.source(id, sourceId);
        Parsed parsed =
                parse(
                        (String) source.get("provider"),
                        (String) source.get("source_url"),
                        approvedOrigins());
        var check = remoteCheck(parsed);
        Object verified = check.get("verified");
        queries.verifySource(
                sourceId, String.valueOf(verified), (Integer) check.get("duration_seconds"));
        check.put("source", sourceResponse(repository.source(sourceId)));
        return videoMapper.verification(check);
    }

    @Transactional
    @Override
    public SourceResponse deleteSource(long id, long sourceId) {
        var deleted = queries.deleteSource(sourceId, id);
        if (deleted == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        }
        return sourceResponse(deleted);
    }

    // ---------- public ----------

    @Override
    public PlaybackResponse publicSources(long id) {
        return cache.read(
                "providers:" + id,
                new com.fasterxml.jackson.core.type.TypeReference<>() {},
                () -> availableSources(id));
    }

    private PlaybackResponse availableSources(long id) {
        var sources =
                withEmbeds(repository.publishedSources(id)).stream()
                        .map(videoMapper::playbackSource)
                        .toList();
        return new PlaybackResponse(new PlaybackConfig(readinessTimeoutMs, maxRetries), sources);
    }

    @Override
    public void playbackEvent(PlaybackEvent event, String clientAddress) {
        if (eventRate.merge(clientAddress, 1, Integer::sum) > 120)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Slow down");
        if (event.getMovie_id() == null
                || event.getEvent_type() == null
                || !EVENTS.contains(event.getEvent_type())
                || (event.getError_code() != null
                        && !event.getError_code().matches("[a-z_]{1,40}")))
            throw bad("Invalid playback event");
        int stored =
                queries.storePlayback(
                        event.getMovie_id(),
                        event.getSource_id(),
                        event.getEvent_type(),
                        event.getError_code());
        if (stored == 0) throw missing();
        if (event.getSource_id() != null
                && (event.getEvent_type().equals("ready")
                        || event.getEvent_type().equals("playing"))) {
            queries.markPlayed(event.getSource_id(), event.getMovie_id());
        }
    }

    @Scheduled(cron = "0 17 3 * * *")
    void prunePlaybackEvents() {
        queries.prunePlaybackEvents();
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
