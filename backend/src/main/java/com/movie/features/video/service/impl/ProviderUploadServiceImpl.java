package com.movie.features.video.service.impl;

import static com.movie.shared.component.VideoProviderHttp.remoteFailure;
import static com.movie.shared.constant.VideoConstants.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.config.VideoIntegrationProperties;
import com.movie.features.video.dto.request.UploadRequest;
import com.movie.features.video.dto.response.UploadedVideo;
import com.movie.features.video.repository.VideoRepository;
import com.movie.features.video.service.ProviderUploadService;
import com.movie.shared.component.VideoProviderHttp;
import com.movie.shared.component.VideoUrls;

import org.springframework.boot.autoconfigure.web.servlet.MultipartProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Semaphore;

@Service
public class ProviderUploadServiceImpl implements ProviderUploadService {
    private final VideoRepository repository;
    private final VideoIntegrationProperties.Dailymotion dailymotion;
    private final VideoIntegrationProperties.PeerTube peertube;
    private final long maxBytes;
    private final VideoProviderHttp http;
    private final Semaphore slots = new Semaphore(2);

    public ProviderUploadServiceImpl(
            VideoRepository repository,
            MultipartProperties multipart,
            VideoIntegrationProperties properties,
            VideoProviderHttp http) {
        this.repository = repository;
        this.dailymotion = properties.dailymotion();
        this.peertube = properties.peertube();
        this.http = http;
        long configuredMaxBytes = properties.upload().maxBytes();
        this.maxBytes =
                configuredMaxBytes < 0 ? multipart.getMaxFileSize().toBytes() : configuredMaxBytes;
    }

    @Override
    public boolean configured(String provider) {
        return switch (provider) {
            case DAILYMOTION ->
                    !dailymotion.clientId().isBlank()
                            && !dailymotion.clientSecret().isBlank()
                            && DAILYMOTION_PROFILE_ID.matcher(dailymotion.profileId()).matches();
            case PEERTUBE ->
                    !peertube.instanceUrl().isBlank()
                            && !peertube.uploadToken().isBlank()
                            && peertube.uploadChannel() > 0;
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
                || !VIDEO_EXTENSIONS.containsKey(
                        file.getContentType() == null ? "" : file.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Check the title, video format and upload size");
        }
        if (!slots.tryAcquire())
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Try again in a minute");
        try {
            return provider.equals(DAILYMOTION)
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
        String token = dailymotionToken();
        String url = uploadDailymotionFile(file, token);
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
        URI uri =
                URI.create(DAILYMOTION_API + "/v2/profiles/" + dailymotion.profileId() + "/videos");
        JsonNode result = http.postJson(uri, token, data);
        String id = http.required(result, result.has("video_id") ? "video_id" : "id");
        if (!DAILYMOTION_ID.matcher(id).matches()) throw remoteFailure();
        return new UploadedVideo(DAILYMOTION, DAILYMOTION_VIDEO_URL + id);
    }

    private String dailymotionToken() throws IOException, InterruptedException {
        String credentials =
                "grant_type=client_credentials&scope=video.manage&client_id="
                        + encode(dailymotion.clientId())
                        + "&client_secret="
                        + encode(dailymotion.clientSecret());
        var result =
                http.postForm(URI.create("https://oauth2.dailymotion.com/v2/token"), credentials);
        return http.required(result, "access_token");
    }

    private String uploadDailymotionFile(MultipartFile file, String token)
            throws IOException, InterruptedException {
        var session = http.post(URI.create(DAILYMOTION_API + "/v2/files/upload_sessions"), token);
        var destination = http.dailymotionUploadUri(http.required(session, "upload_url"));
        var result = http.sendUpload(http.multipart(destination, Map.of(), "file", file, null));
        return http.dailymotionUploadUri(http.required(result, "url")).toString();
    }

    private UploadedVideo peertube(String title, boolean publicAccess, MultipartFile file)
            throws IOException, InterruptedException {
        String origin = VideoUrls.normalizeOrigin(peertube.instanceUrl());
        URI uri = URI.create(origin + PEERTUBE_VIDEO_API + "upload");
        http.checkPublicHost(uri);
        var upload =
                http.multipart(
                        uri,
                        Map.of(
                                "name",
                                title,
                                "channelId",
                                String.valueOf(peertube.uploadChannel()),
                                "privacy",
                                publicAccess ? "1" : "3",
                                "waitTranscoding",
                                "true"),
                        "videofile",
                        file,
                        peertube.uploadToken());
        JsonNode result = http.sendUpload(upload);
        String id = http.required(result.path("video"), "uuid");
        try {
            id = UUID.fromString(id).toString();
        } catch (IllegalArgumentException exception) {
            throw remoteFailure();
        }
        return new UploadedVideo(PEERTUBE, origin + PEERTUBE_WATCH_PATH + id);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
