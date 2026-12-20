package com.movie.features.video.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.web.multipart.MultipartFile;

public record UploadRequest(@NotBlank @Pattern(regexp = "DAILYMOTION|PEERTUBE|RUMBLE") String provider,
                            @NotBlank @Size(max = 120) String title, boolean publicAccess, boolean forKids,
                            @NotNull MultipartFile file) {}
