package com.movie.features.masterdata.service.impl;

import com.movie.shared.constant.MediaHttp;
import com.movie.features.masterdata.dto.request.MediaBatchUploadRequest;
import com.movie.features.masterdata.dto.request.MediaUploadRequest;
import com.movie.features.masterdata.dto.response.UploadResponse;
import com.movie.shared.enums.VariantMode;
import com.movie.features.masterdata.service.MediaReferences;
import com.movie.features.masterdata.service.MediaUploads;
import com.movie.shared.dto.ApiResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MediaUploadsImpl implements MediaUploads {
    private final MediaReferences media;

    @Override
    public ResponseEntity<ApiResponse<UploadResponse>> upload(MediaUploadRequest request) {
        return media.forward(
                HttpMethod.POST,
                MediaHttp.UPLOAD,
                multipart(
                        MediaHttp.FILE,
                        List.of(request.getFile()),
                        request.getCategory(),
                        request.getVariants()),
                MediaType.MULTIPART_FORM_DATA,
                new ParameterizedTypeReference<>() {});
    }

    @Override
    public ResponseEntity<ApiResponse<List<UploadResponse>>> uploadMultiple(
            MediaBatchUploadRequest request) {
        return media.forward(
                HttpMethod.POST,
                MediaHttp.UPLOAD_MULTIPLE,
                multipart(
                        MediaHttp.FILES,
                        request.getFiles(),
                        request.getCategory(),
                        request.getVariants()),
                MediaType.MULTIPART_FORM_DATA,
                new ParameterizedTypeReference<>() {});
    }

    private static MultiValueMap<String, HttpEntity<?>> multipart(
            String part, List<MultipartFile> files, String category, VariantMode variants) {
        var body = new MultipartBodyBuilder();
        Optional.ofNullable(category).ifPresent(value -> body.part(MediaHttp.CATEGORY, value));
        Optional.ofNullable(variants)
                .ifPresent(value -> body.part(MediaHttp.VARIANTS, value.name()));
        files.forEach(file -> body.part(part, file.getResource()));
        return body.build();
    }
}
