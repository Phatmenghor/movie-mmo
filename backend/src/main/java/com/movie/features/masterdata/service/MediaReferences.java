package com.movie.features.masterdata.service;

import com.movie.shared.dto.ApiResponse;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface MediaReferences {
    String asset(String path, String category);

    <T> ResponseEntity<ApiResponse<T>> forward(
            HttpMethod method,
            String path,
            Object body,
            MediaType type,
            ParameterizedTypeReference<ApiResponse<T>> responseType);

    void deleteReplacedPath(String previous, String current);

    void deleteReplaced(Map<String, Object> previous, Map<String, Object> current, String... fields);
}
