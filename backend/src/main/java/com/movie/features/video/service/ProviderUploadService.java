package com.movie.features.video.service;

import com.movie.features.video.dto.VideoDtos.UploadedVideo;
import org.springframework.web.multipart.MultipartFile;

public interface ProviderUploadService {
    boolean configured(String provider);
    UploadedVideo upload(long movieId, String provider, String title, boolean publicAccess, boolean forKids, MultipartFile file);
}
