package com.movie.features.video.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.video.dto.request.UploadRequest;
import com.movie.features.video.dto.response.UploadedVideo;
import com.movie.features.video.repository.VideoRepository;
import com.movie.features.video.service.ProviderUploadService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.web.servlet.MultipartProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;

@Service
public class ProviderUploadServiceImpl implements ProviderUploadService {
    private final VideoRepository repository;
    private final ObjectMapper json;
    private final String dmClient;
    private final String dmSecret;
    private final String dmProfile;
    private final String peerOrigin;
    private final String peerToken;
    private final int peerChannel;
    private final long maxBytes;
    private final Semaphore slots = new Semaphore(2);
    private final HttpClient http =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();

    public ProviderUploadServiceImpl(
            VideoRepository repository,
            ObjectMapper json,
            MultipartProperties multipart,
            @Value("${DAILYMOTION_CLIENT_ID:}") String dmClient,
            @Value("${DAILYMOTION_CLIENT_SECRET:}") String dmSecret,
            @Value("${DAILYMOTION_PROFILE_ID:}") String dmProfile,
            @Value("${PEERTUBE_INSTANCE_URL:}") String peerOrigin,
            @Value("${PEERTUBE_UPLOAD_TOKEN:}") String peerToken,
            @Value("${PEERTUBE_UPLOAD_CHANNEL:0}") int peerChannel,
            @Value("${VIDEO_UPLOAD_MAX_BYTES:-1}") long maxBytes) {
        this.repository = repository;
        this.json = json;
        this.dmClient = dmClient;
        this.dmSecret = dmSecret;
        this.dmProfile = dmProfile;
        this.peerOrigin = peerOrigin;
        this.peerToken = peerToken;
        this.peerChannel = peerChannel;
        this.maxBytes = maxBytes < 0 ? multipart.getMaxFileSize().toBytes() : maxBytes;
    }

    @Override
    public boolean configured(String provider) {
        return switch (provider) {
            case "DAILYMOTION" ->
                    !dmClient.isBlank()
                            && !dmSecret.isBlank()
                            && dmProfile.matches("[A-Za-z0-9_-]{2,64}");
            case "PEERTUBE" -> !peerOrigin.isBlank() && !peerToken.isBlank() && peerChannel > 0;
            default -> false;
        };
    }

    @Override
    public UploadedVideo upload(long movieId, UploadRequest request) {
        String provider = request.getProvider();
        String title = request.getTitle();
        MultipartFile file = request.getFile();
        if (!configured(provider) || !repository.uploadEnabled(provider)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Upload is unavailable for this provider");
        }
        if (!repository.movieExists(movieId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found");
        if (title.isBlank()
                || title.length() > 120
                || file.isEmpty()
                || (maxBytes >= 0 && file.getSize() > maxBytes)
                || !Set.of("video/mp4", "video/webm", "video/quicktime", "video/x-matroska")
                        .contains(file.getContentType() == null ? "" : file.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Check the title, video format and upload size");
        }
        if (!slots.tryAcquire())
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Try again in a minute");
        try {
            return provider.equals("DAILYMOTION")
                    ? dailymotion(title, request.isPublicAccess(), request.isForKids(), file)
                    : peertube(title, request.isPublicAccess(), file);
        } catch (IOException | UncheckedIOException exception) {
            throw remoteFailure();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw remoteFailure();
        } finally {
            slots.release();
        }
    }

    private UploadedVideo dailymotion(
            String title, boolean publicAccess, boolean forKids, MultipartFile file)
            throws IOException, InterruptedException {
        String credentials =
                "grant_type=client_credentials&scope=video.manage&client_id="
                        + encode(dmClient)
                        + "&client_secret="
                        + encode(dmSecret);
        String token =
                required(
                        send(
                                request(URI.create("https://oauth2.dailymotion.com/v2/token"))
                                        .header("Content-Type", "application/x-www-form-urlencoded")
                                        .POST(BodyPublishers.ofString(credentials))
                                        .build()),
                        "access_token");
        JsonNode session =
                send(
                        request(URI.create("https://api.dailymotion.com/v2/files/upload_sessions"))
                                .header("Authorization", "Bearer " + token)
                                .POST(BodyPublishers.noBody())
                                .build());
        var upload =
                multipart(
                        dailymotionUploadUri(required(session, "upload_url")),
                        Map.of(),
                        "file",
                        file,
                        null);
        String url = dailymotionUploadUri(required(send(upload), "url")).toString();
        var data =
                Map.of(
                        "title",
                        title,
                        "visibility",
                        publicAccess ? "public" : "private",
                        "is_for_kids",
                        forKids,
                        "source",
                        Map.of("file_url", url));
        JsonNode result =
                send(
                        request(
                                        URI.create(
                                                "https://api.dailymotion.com/v2/profiles/"
                                                        + dmProfile
                                                        + "/videos"))
                                .header("Authorization", "Bearer " + token)
                                .header("Content-Type", "application/json")
                                .POST(BodyPublishers.ofByteArray(json.writeValueAsBytes(data)))
                                .build());
        String id = required(result, result.has("video_id") ? "video_id" : "id");
        if (!id.matches("[A-Za-z0-9]{5,12}")) throw remoteFailure();
        return new UploadedVideo("DAILYMOTION", "https://www.dailymotion.com/video/" + id);
    }

    private UploadedVideo peertube(String title, boolean publicAccess, MultipartFile file)
            throws IOException, InterruptedException {
        String origin = VideoServiceImpl.normalizeOrigin(peerOrigin);
        URI uri = URI.create(origin + "/api/v1/videos/upload");
        checkPublicHost(uri);
        var upload =
                multipart(
                        uri,
                        Map.of(
                                "name",
                                title,
                                "channelId",
                                String.valueOf(peerChannel),
                                "privacy",
                                publicAccess ? "1" : "3",
                                "waitTranscoding",
                                "true"),
                        "videofile",
                        file,
                        peerToken);
        String id = required(send(upload).path("video"), "uuid");
        try {
            id = UUID.fromString(id).toString();
        } catch (IllegalArgumentException exception) {
            throw remoteFailure();
        }
        return new UploadedVideo("PEERTUBE", origin + "/w/" + id);
    }

    private static HttpRequest multipart(
            URI uri, Map<String, String> fields, String part, MultipartFile file, String token) {
        String boundary = "ShadowMovies-" + UUID.randomUUID();
        var body = new ArrayList<BodyPublisher>();
        fields.forEach(
                (name, value) ->
                        body.add(
                                BodyPublishers.ofString(
                                        "--"
                                                + boundary
                                                + "\r\nContent-Disposition: form-data; name=\""
                                                + name
                                                + "\"\r\n\r\n"
                                                + value
                                                + "\r\n")));
        String extension =
                switch (file.getContentType()) {
                    case "video/webm" -> "webm";
                    case "video/quicktime" -> "mov";
                    case "video/x-matroska" -> "mkv";
                    default -> "mp4";
                };
        body.add(
                BodyPublishers.ofString(
                        "--"
                                + boundary
                                + "\r\nContent-Disposition: form-data; name=\""
                                + part
                                + "\"; filename=\"video."
                                + extension
                                + "\"\r\nContent-Type: "
                                + file.getContentType()
                                + "\r\n\r\n"));
        var stream =
                BodyPublishers.ofInputStream(
                        () -> {
                            try {
                                return file.getInputStream();
                            } catch (IOException exception) {
                                throw new UncheckedIOException(exception);
                            }
                        });
        body.add(BodyPublishers.fromPublisher(stream, file.getSize()));
        body.add(BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
        var request =
                request(uri)
                        .timeout(Duration.ofMinutes(8))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary);
        if (token != null) request.header("Authorization", "Bearer " + token);
        return request.POST(BodyPublishers.concat(body.toArray(BodyPublisher[]::new))).build();
    }

    private JsonNode send(HttpRequest request) throws IOException, InterruptedException {
        var result = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (var stream = result.body()) {
            if (result.statusCode() < 200 || result.statusCode() >= 300) throw remoteFailure();
            var body = stream.readNBytes(256 * 1024 + 1);
            if (body.length > 256 * 1024) throw remoteFailure();
            return json.readTree(body);
        }
    }

    private static HttpRequest.Builder request(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json");
    }

    static URI dailymotionUploadUri(String value) throws IOException {
        URI uri = VideoServiceImpl.https(value);
        if (!uri.getHost().toLowerCase(java.util.Locale.ROOT).endsWith(".dailymotion.com")
                || uri.getPort() != -1 && uri.getPort() != 443) {
            throw remoteFailure();
        }
        checkPublicHost(uri);
        return uri;
    }

    private static void checkPublicHost(URI uri) throws IOException {
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            if (VideoServiceImpl.privateAddress(address)) throw remoteFailure();
        }
    }

    private static String required(JsonNode data, String key) {
        String value = data.path(key).asText("");
        if (value.isBlank()) throw remoteFailure();
        return value;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static ResponseStatusException remoteFailure() {
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "The provider did not accept the video");
    }
}
