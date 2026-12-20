package com.movie.features.media.service;

import com.movie.shared.dto.ApiResponse;
import com.movie.features.media.dto.request.ReferenceRequest;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import com.movie.features.media.repository.MediaCleanupRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service

public class MediaReferences {
    private final MediaCleanupRepository cleanup;
    private final RestClient storage;
    private final String key;
    private final String project;

    public MediaReferences(MediaCleanupRepository cleanup, @Value("${MEDIA_MIDDLEWARE_URL:http://localhost:8390}") String url,
                           @Value("${MEDIA_KEY}") String key, @Value("${MEDIA_PROJECT:movie}") String project) {
        this.cleanup = cleanup;
        this.key = key;
        if (!project.matches("[a-z][a-z0-9-]{0,31}")) throw new IllegalArgumentException("Invalid MEDIA_PROJECT");
        this.project = project;
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.storage = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public String asset(String path, String category) {
        if (path == null || path.isBlank()) return null;
        try {
            var response = storage.post().uri("/api/v1/media/references")
                    .header("X-Project-Key", key).body(new ReferenceRequest(path, category))
                    .retrieve().body(new ParameterizedTypeReference<ApiResponse<String>>() {});
            if (response != null && response.getData() != null) return response.getData();
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 400 || error.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image does not exist or is not allowed for this field");
            }
            throw unavailable();
        } catch (RestClientException error) {
            throw unavailable();
        }
        throw unavailable();
    }

    public String project() { return project; }

    public ResponseEntity<byte[]> forward(HttpMethod method, String path, Object body, MediaType type) {
        try {
            var request = storage.method(method).uri("/api/v1/media" + path)
                    .header("X-Project-Key", key);
            if (body != null) request.contentType(type).body(body);
            return request.exchange((incoming, response) -> {
                var outgoing = ResponseEntity.status(response.getStatusCode());
                var contentType = response.getHeaders().getContentType();
                if (contentType != null) outgoing.contentType(contentType);
                return outgoing.body(response.getBody().readAllBytes());
            });
        } catch (RestClientException error) {
            throw unavailable();
        }
    }

    public void lock() { cleanup.lockReferences(); }

    public void queuePath(String previous, String current) {
        if (previous != null && previous.startsWith("/media/") && !previous.equals(current)) cleanup.queue(previous);
    }

    public void queueReplaced(Map<String, Object> previous, Map<String, Object> current, String... fields) {
        for (String field : fields) {
            if (previous.get(field) instanceof String old) queuePath(old, (String) current.get(field));
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Media storage unavailable");
    }
}
