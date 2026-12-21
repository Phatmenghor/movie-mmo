package com.movie.features.masterdata.service.impl;

import com.movie.config.MediaIntegrationProperties;
import com.movie.exception.ApiException;
import com.movie.features.masterdata.dto.filter.MediaAssetFilterRequest;
import com.movie.features.masterdata.dto.response.AssetResponse;
import com.movie.features.masterdata.repository.MediaCleanupRepository;
import com.movie.features.masterdata.service.MediaReferences;
import com.movie.shared.constant.HttpErrorCode;
import com.movie.shared.constant.MediaHttp;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.ErrorDetails;
import com.movie.shared.dto.PaginationResponse;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Service
public class MediaReferencesImpl implements MediaReferences {
    private final MediaCleanupRepository cleanup;
    private final RestClient storage;
    private final String key;

    public MediaReferencesImpl(
            MediaCleanupRepository cleanup, MediaIntegrationProperties properties) {
        this.cleanup = cleanup;
        this.key = properties.key();
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.storage =
                RestClient.builder()
                        .baseUrl(properties.middlewareUrl())
                        .requestFactory(factory)
                        .build();
    }

    public String asset(String path) {
        if (path == null || path.isBlank()) return null;
        final String imagePath;
        final UUID id;
        try {
            imagePath = URI.create(path).getPath();
            if (imagePath == null || !imagePath.startsWith("/media/")) throw invalidImage();
            id = UUID.fromString(imagePath.substring(imagePath.lastIndexOf('/') + 1));
        } catch (IllegalArgumentException error) {
            throw invalidImage();
        }

        try {
            var response =
                    storage.get()
                            .uri(MediaHttp.API_PATH + "/{id}", id)
                            .header(MediaHttp.PROJECT_KEY, key)
                            .retrieve()
                            .body(new ParameterizedTypeReference<ApiResponse<AssetResponse>>() {});
            if (response != null && response.getData() != null) {
                if (imagePath.equals(response.getData().getPath())) return imagePath;
                throw invalidImage();
            }
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 400 || error.getStatusCode().value() == 404) {
                throw invalidImage();
            }
            throw unavailable(error);
        } catch (RestClientException error) {
            throw unavailable(error);
        }
        throw unavailable(null);
    }

    private static ResponseStatusException invalidImage() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Image does not exist or is unavailable for this project");
    }

    @Override
    public ResponseEntity<ApiResponse<PaginationResponse<AssetResponse>>> list(
            MediaAssetFilterRequest filter) {
        try {
            return storage.get()
                    .uri(
                            builder ->
                                    builder.path(MediaHttp.API_PATH)
                                            .queryParam("search", "{search}")
                                            .queryParam("pageNo", filter.getPageNo())
                                            .queryParam("pageSize", filter.getPageSize())
                                            .queryParam("sortBy", "{sortBy}")
                                            .queryParam("sortDirection", "{sortDirection}")
                                            .build(
                                                    java.util.Objects.toString(
                                                            filter.getSearch(), ""),
                                                    java.util.Objects.toString(
                                                            filter.getSortBy(), ""),
                                                    java.util.Objects.toString(
                                                            filter.getSortDirection(), "")))
                    .header(MediaHttp.PROJECT_KEY, key)
                    .exchange(
                            (request, response) ->
                                    readResponse(
                                            response,
                                            new ParameterizedTypeReference<
                                                    ApiResponse<
                                                            PaginationResponse<
                                                                    AssetResponse>>>() {}));
        } catch (RestClientException error) {
            throw unavailable(error);
        }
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
                            .uri(MediaHttp.API_PATH + path)
                            .header(MediaHttp.PROJECT_KEY, key)
                            .accept(MediaType.APPLICATION_JSON);
            if (body != null) request.contentType(type).body(body);
            return request.exchange((incoming, response) -> readResponse(response, responseType));
        } catch (RestClientException error) {
            throw unavailable(error);
        }
    }

    private static <T> ResponseEntity<ApiResponse<T>> readResponse(
            ConvertibleClientHttpResponse response,
            ParameterizedTypeReference<ApiResponse<T>> responseType)
            throws java.io.IOException {
        var status = response.getStatusCode();
        if (status.is3xxRedirection()
                || status.is5xxServerError()
                || status.value() == 401
                || status.value() == 403) {
            throw unavailable(null);
        }
        if (status.is4xxClientError()) {
            var failure =
                    response.bodyTo(new ParameterizedTypeReference<ApiResponse<ErrorDetails>>() {});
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
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(payload);
    }

    public void deleteReplacedPath(String previous, String current) {
        if (previous != null && previous.startsWith("/media/") && !previous.equals(current))
            cleanup.softDelete(previous);
    }

    public void deleteReplaced(
            Map<String, Object> previous, Map<String, Object> current, String... fields) {
        for (String field : fields) {
            if (previous.get(field) instanceof String old)
                deleteReplacedPath(old, (String) current.get(field));
        }
    }

    private static ApiException unavailable(Throwable cause) {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE, HttpErrorCode.SERVICE_UNAVAILABLE, cause);
    }
}
