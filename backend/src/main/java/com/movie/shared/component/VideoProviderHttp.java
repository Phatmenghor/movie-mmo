package com.movie.shared.component;

import static com.movie.shared.constant.VideoConstants.VIDEO_EXTENSIONS;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class VideoProviderHttp {
    private static final int RESPONSE_LIMIT_BYTES = 256 * 1024;

    private final ObjectMapper json;
    private final HttpClient healthClient = client(Duration.ofSeconds(4));
    private final HttpClient uploadClient = client(Duration.ofSeconds(5));

    public VideoProviderHttp(ObjectMapper json) {
        this.json = json;
    }

    private static HttpClient client(Duration connectTimeout) {
        return HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public record Response(int statusCode, String body) {}

    /**
     * All outbound requests go to fixed provider hosts or to admin-approved PeerTube origins;
     * redirects are never followed.
     */
    public Response get(URI uri, boolean checkAddress) throws IOException, InterruptedException {
        if (checkAddress) {
            if (!"https".equals(uri.getScheme()) || !VideoUrls.publicHostname(uri.getHost()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blocked address");
            try {
                if (resolvesToPrivateAddress(uri))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blocked address");
            } catch (UnknownHostException exception) {
                throw new IOException("unresolved");
            }
        }
        var response =
                healthClient.send(
                        request(uri)
                                .timeout(Duration.ofSeconds(6))
                                .header("User-Agent", "ShadowMovies-health/1.0")
                                .GET()
                                .build(),
                        HttpResponse.BodyHandlers.ofInputStream());
        try (var in = response.body()) {
            return new Response(
                    response.statusCode(), new String(in.readNBytes(RESPONSE_LIMIT_BYTES), UTF_8));
        }
    }

    public HttpRequest multipart(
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
        String extension = VIDEO_EXTENSIONS.get(file.getContentType());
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
                        .header(
                                "Content-Type",
                                MediaType.MULTIPART_FORM_DATA_VALUE + "; boundary=" + boundary);
        authorize(request, token);
        return request.POST(BodyPublishers.concat(body.toArray(BodyPublisher[]::new))).build();
    }

    public JsonNode sendUpload(HttpRequest request) throws IOException, InterruptedException {
        var result = uploadClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (var stream = result.body()) {
            if (result.statusCode() < 200 || result.statusCode() >= 300) throw remoteFailure();
            var body = stream.readNBytes(RESPONSE_LIMIT_BYTES + 1);
            if (body.length > RESPONSE_LIMIT_BYTES) throw remoteFailure();
            return json.readTree(body);
        }
    }

    public JsonNode post(URI uri, String token) throws IOException, InterruptedException {
        return sendUpload(authorize(request(uri), token).POST(BodyPublishers.noBody()).build());
    }

    public JsonNode postForm(URI uri, String body) throws IOException, InterruptedException {
        return sendUpload(
                request(uri)
                        .header("Content-Type", MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                        .POST(BodyPublishers.ofString(body))
                        .build());
    }

    public JsonNode postJson(URI uri, String token, Map<String, ?> body)
            throws IOException, InterruptedException {
        return sendUpload(
                authorize(request(uri), token)
                        .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .POST(BodyPublishers.ofByteArray(json.writeValueAsBytes(body)))
                        .build());
    }

    private static HttpRequest.Builder authorize(HttpRequest.Builder request, String token) {
        if (token != null) request.header("Authorization", "Bearer " + token);
        return request;
    }

    private static HttpRequest.Builder request(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("Accept", MediaType.APPLICATION_JSON_VALUE);
    }

    public URI dailymotionUploadUri(String value) throws IOException {
        URI uri = VideoUrls.https(value);
        if (!uri.getHost().toLowerCase(Locale.ROOT).endsWith(".dailymotion.com")
                || uri.getPort() != -1 && uri.getPort() != 443) {
            throw remoteFailure();
        }
        checkPublicHost(uri);
        return uri;
    }

    public void checkPublicHost(URI uri) throws IOException {
        if (resolvesToPrivateAddress(uri)) throw remoteFailure();
    }

    private static boolean resolvesToPrivateAddress(URI uri) throws UnknownHostException {
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            if (VideoUrls.privateAddress(address)) return true;
        }
        return false;
    }

    public String required(JsonNode data, String key) {
        String value = data.path(key).asText("");
        if (value.isBlank()) throw remoteFailure();
        return value;
    }

    public static ResponseStatusException remoteFailure() {
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "The provider did not accept the video");
    }
}
