package com.movie.features.media.service.impl;

import com.movie.features.media.constant.MediaHttp;
import com.movie.features.media.dto.request.ReferenceRequest;
import com.movie.features.media.repository.MediaCleanupRepository;
import com.movie.features.media.service.MediaReferences;
import com.movie.shared.constant.HttpErrorCode;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.ErrorDetails;
import com.movie.shared.error.ApiException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

@Service
public class MediaReferencesImpl implements MediaReferences {
    private final MediaCleanupRepository cleanup;
    private final RestClient storage;
    private final String key;

    public MediaReferencesImpl(
            MediaCleanupRepository cleanup,
            @Value("${MEDIA_MIDDLEWARE_URL:http://localhost:8390}") String url,
            @Value("${MEDIA_KEY}") String key) {
        this.cleanup = cleanup;
        this.key = key;
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.storage = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public String asset(String path, String category) {
        if (path == null || path.isBlank()) return null;
        try {
            var response =
                    storage.post()
                            .uri("/api/v1/media/references")
                            .header(MediaHttp.PROJECT_KEY, key)
                            .body(new ReferenceRequest(path, category))
                            .retrieve()
                            .body(new ParameterizedTypeReference<ApiResponse<String>>() {});
            if (response != null && response.getData() != null) return response.getData();
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 400 || error.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Image does not exist or is not allowed for this field");
            }
            throw unavailable(error);
        } catch (RestClientException error) {
            throw unavailable(error);
        }
        throw unavailable(null);
    }

    public <T> ResponseEntity<ApiResponse<T>> forward(
            HttpMethod method,
            String path,
            Object body,
            MediaType type,
            ParameterizedTypeReference<ApiResponse<T>> responseType) {
        try {
            var request =
                    storage.method(method)
                            .uri("/api/v1/media" + path)
                            .header(MediaHttp.PROJECT_KEY, key)
                            .accept(MediaType.APPLICATION_JSON);
            if (body != null) request.contentType(type).body(body);
            return request.exchange(
                    (incoming, response) -> {
                        var status = response.getStatusCode();
                        if (status.is3xxRedirection()
                                || status.is5xxServerError()
                                || status.value() == 401
                                || status.value() == 403) {
                            throw unavailable(null);
                        }
                        if (status.is4xxClientError()) {
                            var failure =
                                    response.bodyTo(
                                            new ParameterizedTypeReference<
                                                    ApiResponse<ErrorDetails>>() {});
                            if (failure == null || failure.isSuccess() || failure.getData() == null)
                                throw unavailable(null);
                            var details = failure.getData();
                            var code = details.getErrorCode();
                            if (code == null || code.isBlank()) throw unavailable(null);
                            throw new ApiException(
                                    status,
                                    code,
                                    failure.getMessage(),
                                    details.getFields() == null ? Map.of() : details.getFields());
                        }
                        var payload = response.bodyTo(responseType);
                        if (payload == null || !payload.isSuccess() || payload.getData() == null)
                            throw unavailable(null);
                        return ResponseEntity.status(status)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(payload);
                    });
        } catch (RestClientException error) {
            throw unavailable(error);
        }
    }

    public void lock() {
        cleanup.lockReferences();
    }

    public void queuePath(String previous, String current) {
        if (previous != null && previous.startsWith("/media/") && !previous.equals(current))
            cleanup.queue(previous);
    }

    public void queueReplaced(
            Map<String, Object> previous, Map<String, Object> current, String... fields) {
        for (String field : fields) {
            if (previous.get(field) instanceof String old)
                queuePath(old, (String) current.get(field));
        }
    }

    private static ApiException unavailable(Throwable cause) {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE, HttpErrorCode.SERVICE_UNAVAILABLE, cause);
    }
}
