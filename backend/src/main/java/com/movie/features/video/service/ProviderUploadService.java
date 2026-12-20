package com.movie.features.video.service;

import com.movie.features.video.dto.response.UploadedVideo;
import com.movie.features.video.dto.request.UploadRequest;

public interface ProviderUploadService {
    boolean configured(String provider);
    UploadedVideo upload(long movieId, UploadRequest request);
}
