package com.movie.features.media.service;

import com.movie.features.media.dto.request.MediaBatchUploadRequest;
import com.movie.features.media.dto.request.MediaUploadRequest;
import com.movie.features.media.dto.response.UploadResponse;
import com.movie.global.dto.ApiResponse;

import org.springframework.http.ResponseEntity;

import java.util.List;

public interface MediaUploads {
    ResponseEntity<ApiResponse<UploadResponse>> upload(MediaUploadRequest request);

    ResponseEntity<ApiResponse<List<UploadResponse>>> uploadMultiple(
            MediaBatchUploadRequest request);
}
