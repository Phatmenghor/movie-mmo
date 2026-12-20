package com.movie.features.video.service;

import com.movie.features.video.dto.VideoDtos.UploadedVideo;
import com.movie.features.video.dto.VideoDtos.UploadRequest;

public interface ProviderUploadService {
    boolean configured(String provider);
    UploadedVideo upload(long movieId, UploadRequest request);
}
