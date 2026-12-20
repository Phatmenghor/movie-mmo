package com.movie.features.video.service;

import com.movie.features.video.dto.request.UploadRequest;
import com.movie.features.video.dto.response.UploadedVideo;

public interface ProviderUploadService {
    boolean configured(String provider);

    UploadedVideo upload(long movieId, UploadRequest request);
}
