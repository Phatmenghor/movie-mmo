package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.request.MediaBatchUploadRequest;
import com.movie.features.masterdata.dto.request.MediaUploadRequest;
import com.movie.features.masterdata.dto.response.UploadResponse;
import com.movie.shared.dto.ApiResponse;

import org.springframework.http.ResponseEntity;

import java.util.List;

public interface MediaUploads {
    ResponseEntity<ApiResponse<UploadResponse>> upload(MediaUploadRequest request);

    ResponseEntity<ApiResponse<List<UploadResponse>>> uploadMultiple(
            MediaBatchUploadRequest request);
}
