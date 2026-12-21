package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.filter.MediaAssetFilterRequest;
import com.movie.features.masterdata.dto.response.AssetResponse;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface MediaReferences {
    ResponseEntity<ApiResponse<PaginationResponse<AssetResponse>>> list(
            MediaAssetFilterRequest filter);

    String asset(String path);

    <T> ResponseEntity<ApiResponse<T>> forward(
            HttpMethod method,
            String path,
            Object body,
            MediaType type,
            ParameterizedTypeReference<ApiResponse<T>> responseType);

    void deleteReplacedPath(String previous, String current);

    void deleteReplaced(
            Map<String, Object> previous, Map<String, Object> current, String... fields);
}
