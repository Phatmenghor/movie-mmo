package com.movie.features.video.service.impl;

import static com.movie.shared.constant.VideoConstants.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.config.VideoIntegrationProperties;
import com.movie.features.masterdata.service.PublicCache;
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
import com.movie.features.video.service.ProviderUploadService;
import com.movie.features.video.service.VideoService;
import com.movie.shared.component.VideoProviderHttp;
import com.movie.shared.component.VideoUrls;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntPredicate;

/**
 * Dailymotion, Rumble and PeerTube: provider configuration, per-movie sources, health and playback
 * events.
 */
@Service
public class VideoServiceImpl implements VideoService {
    private final PublicCache cache;
    private final VideoQueries queries;
    private final VideoRepository repository;
    private final ProviderUploadService uploads;
    private final ObjectMapper mapper;
    private final VideoMapper videoMapper;
    private final String envOrigins;
    private final String dailymotionClientId;
    private final String dailymotionClientSecret;
    private final String dailymotionPlayerId;
    private final int readinessTimeoutMs;
    private final int maxRetries;
    private final VideoProviderHttp http;
    private final Map<String, Integer> eventRate = new ConcurrentHashMap<>();

    public VideoServiceImpl(
            VideoQueries queries,
            VideoRepository repository,
            ProviderUploadService uploads,
            ObjectMapper mapper,
            VideoMapper videoMapper,
            PublicCache cache,
            VideoIntegrationProperties properties,
            VideoProviderHttp http) {
        this.queries = queries;
        this.repository = repository;
        this.uploads = uploads;
        this.cache = cache;
        this.mapper = mapper;
        this.videoMapper = videoMapper;
        this.http = http;
        var peertube = properties.peertube();
        var dailymotion = properties.dailymotion();
        var playback = properties.playback();
        this.envOrigins = peertube.instanceUrl() + "," + peertube.allowedOrigins();
        this.dailymotionClientId = dailymotion.clientId();
        this.dailymotionClientSecret = dailymotion.clientSecret();
        this.dailymotionPlayerId =
                DAILYMOTION_PLAYER_ID.matcher(dailymotion.playerId()).matches()
                        ? dailymotion.playerId()
                        : "";
        this.readinessTimeoutMs = Math.max(2000, Math.min(120000, playback.readinessTimeoutMs()));
        this.maxRetries = Math.max(0, Math.min(5, playback.maxRetries()));
    }

    @lombok.Value
    static class Probe {
        boolean up;
        String code;
    }

    public static Parsed parse(String provider, String input, Set<String> peertubeOrigins) {
        return VideoUrls.parse(provider, input, peertubeOrigins);
    }

    public static String normalizeOrigin(String value) {
        return VideoUrls.normalizeOrigin(value);
    }

    public static boolean privateAddress(InetAddress address) {
        return VideoUrls.privateAddress(address);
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
            if (code.equals(PEERTUBE)) {
                var origins = new ArrayList<>(approvedOrigins());
                out.put("allowed_origins", origins);
            }
            out.put("config_keys", config.size());
        } catch (IOException exception) {
            out.remove("configuration");
        }
        boolean account =
                code.equals(DAILYMOTION)
                        && !dailymotionClientId.isBlank()
                        && !dailymotionClientSecret.isBlank();
        out.put("account_configured", account);
        out.put("upload_quota", null);
        boolean apiUpload = uploads.configured(code);
        out.put("auto_upload_available", apiUpload);
        if (code.equals(PEERTUBE)) out.put("account_configured", apiUpload);
        String playerEvents =
                switch (code) {
                    case PEERTUBE -> "embed_api";
                    case DAILYMOTION -> "iframe_postmessage_unverified";
                    default -> "none";
                };
        out.put(
                "capabilities",
                new Capabilities(
                        true, true, true, apiUpload, true, playerEvents, code.equals(PEERTUBE)));
        return out;
    }

    private ProviderResponse providerResponse(Map<String, Object> row) {
        return videoMapper.provider(present(row));
    }

    @Override
    public List<ProviderResponse> providers() {
        return repository.providers().stream().map(this::providerResponse).toList();
    }

    @Override
    public ProviderResponse getProvider(long id) {
        return providerResponse(repository.provider(id));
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
        if (update.getPriority() != null) checkPriority(update.getPriority());
        String name = update.getDisplay_name();
        if (name != null && (name.isEmpty() || name.length() > 50))
            throw bad("Display name must be 1 to 50 characters");
        if (update.getAllowed_origins() != null && !code.equals(PEERTUBE))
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
            return switch (code) {
                case DAILYMOTION ->
                        probeEndpoint(
                                DAILYMOTION_API + "/videos?limit=1",
                                false,
                                status -> status == 200);
                case RUMBLE -> probeEndpoint("https://rumble.com/", false, status -> status < 500);
                default -> probePeerTube();
            };
        } catch (ResponseStatusException exception) {
            return new Probe(false, "blocked_address");
        } catch (IOException exception) {
            return new Probe(false, "unreachable");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new Probe(false, "interrupted");
        }
    }

    private Probe probeEndpoint(String url, boolean checkAddress, IntPredicate isUp)
            throws IOException, InterruptedException {
        int status = http.get(URI.create(url), checkAddress).statusCode();
        return new Probe(isUp.test(status), "http_" + status);
    }

    private Probe probePeerTube() throws IOException, InterruptedException {
        var origins = approvedOrigins();
        if (origins.isEmpty()) return new Probe(false, NO_INSTANCE_CONFIGURED);
        Probe last = new Probe(false, "unreachable");
        for (String origin : origins) {
            last = probeEndpoint(origin + "/api/v1/config", true, status -> status == 200);
            if (last.isUp()) return last;
        }
        return last;
    }

    private void recordHealth(long providerId, Probe probe) {
        if (NO_INSTANCE_CONFIGURED.equals(probe.getCode())) {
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

    // ---------- source validation and CRUD ----------

    @Override
    public ValidationResponse validate(Validate request) {
        Parsed parsed = parse(request.getProvider(), request.getUrl(), approvedOrigins());
        Verification check =
                Boolean.TRUE.equals(request.getCheck())
                        ? remoteCheck(parsed)
                        : new Verification(null, null);
        return new ValidationResponse(
                true,
                parsed.getProvider(),
                parsed.getExternalId(),
                embed(parsed.getProvider(), parsed.getEmbedUrl(), parsed.getExternalId()),
                parsed.getSourceUrl(),
                check.verified(),
                check.message(),
                check.durationSeconds(),
                check.title());
    }

    private record Verification(
            Boolean verified, String message, Integer durationSeconds, String title) {
        Verification(Boolean verified, String message) {
            this(verified, message, null, null);
        }

        static Verification fromMetadata(
                Boolean verified, String message, JsonNode metadata, String titleField) {
            return new Verification(
                    verified,
                    message,
                    metadata.hasNonNull("duration") ? metadata.get("duration").asInt() : null,
                    metadata.hasNonNull(titleField) ? metadata.get(titleField).asText() : null);
        }
    }

    /** Best-effort check against the provider's public metadata. */
    private Verification remoteCheck(Parsed parsed) {
        try {
            return switch (parsed.getProvider()) {
                case DAILYMOTION -> checkDailymotion(parsed.getExternalId());
                case PEERTUBE -> checkPeerTube(parsed);
                default ->
                        new Verification(
                                null,
                                "Rumble has no verified public metadata API; check the preview"
                                        + " manually");
            };
        } catch (IOException | ResponseStatusException exception) {
            return new Verification(null, "Provider could not be reached for verification");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new Verification(null, "Verification interrupted");
        }
    }

    private Verification checkDailymotion(String id) throws IOException, InterruptedException {
        var response =
                http.get(
                        URI.create(
                                DAILYMOTION_API
                                        + "/video/"
                                        + id
                                        + "?fields=id,title,duration,allow_embed,status"),
                        false);
        int status = response.statusCode();
        if (status != 200) {
            return new Verification(
                    false,
                    status == 404
                            ? "Dailymotion reports this video does not exist"
                            : "Dailymotion returned HTTP " + status);
        }
        JsonNode metadata = mapper.readTree(response.body());
        boolean embeddable =
                metadata.path("allow_embed").asBoolean(false)
                        && "published".equals(metadata.path("status").asText());
        return Verification.fromMetadata(
                embeddable,
                embeddable
                        ? "Video found on Dailymotion"
                        : "Video exists but is not published or embedding is disabled",
                metadata,
                "title");
    }

    private Verification checkPeerTube(Parsed parsed) throws IOException, InterruptedException {
        String embed = parsed.getEmbedUrl();
        String origin = embed.substring(0, embed.indexOf(PEERTUBE_EMBED_PATH));
        var response =
                http.get(URI.create(origin + PEERTUBE_VIDEO_API + parsed.getExternalId()), true);
        if (response.statusCode() != 200)
            return new Verification(
                    false, "PeerTube instance returned HTTP " + response.statusCode());
        return Verification.fromMetadata(
                true,
                "Video found on the PeerTube instance",
                mapper.readTree(response.body()),
                "name");
    }

    /**
     * Dailymotion's current embeds need a Player ID created in the owner's Dailymotion account;
     * without one the legacy embed URL (which Dailymotion redirects to its player endpoint) is used
     * and may be refused.
     */
    private String embed(String provider, String stored, String externalId) {
        if (DAILYMOTION.equals(provider) && !dailymotionPlayerId.isEmpty()) {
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
        return withEmbeds(repository.movieSources(id)).stream().map(videoMapper::source).toList();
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
        checkPriority(priority);
        String name =
                input.getDisplay_name() == null || input.getDisplay_name().isBlank()
                        ? provider.getDisplayName()
                        : input.getDisplay_name();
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
        return videoMapper.source(repository.source(created));
    }

    @Transactional
    @Override
    public SourceResponse updateSource(long id, long sourceId, SourceUpdate input) {
        repository.source(id, sourceId);
        if (input.getPriority() != null) checkPriority(input.getPriority());
        String name = input.getDisplay_name();
        if (name != null && (name.isEmpty() || name.length() > 80))
            throw bad("Display name must be 1 to 80 characters");
        queries.updateSource(sourceId, name, input.getPriority(), input.getEnabled());
        return videoMapper.source(repository.source(sourceId));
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
        queries.verifySource(sourceId, String.valueOf(check.verified()), check.durationSeconds());
        return new SourceVerificationResponse(
                check.verified(),
                check.message(),
                check.durationSeconds(),
                check.title(),
                videoMapper.source(repository.source(sourceId)));
    }

    @Transactional
    @Override
    public SourceResponse deleteSource(long id, long sourceId) {
        var deleted = queries.deleteSource(sourceId, id);
        if (deleted == null) throw missing();
        return videoMapper.source(deleted);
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
                withEmbeds(repository.publicSources(id)).stream()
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
                || !PLAYBACK_EVENTS.contains(event.getEvent_type())
                || (event.getError_code() != null
                        && !PLAYBACK_ERROR_CODE.matcher(event.getError_code()).matches()))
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

    private static void checkPriority(int priority) {
        if (priority < 1 || priority > 1000) throw bad("Priority must be between 1 and 1000");
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
