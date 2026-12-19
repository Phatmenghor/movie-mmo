package com.movie.features.video.controller;

import com.movie.features.video.dto.VideoDtos.UploadedVideo;
import com.movie.features.video.service.ProviderUploadService;
import com.movie.shared.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin/movies/{id}/sources/upload")
public class VideoUploadController {
    private final ProviderUploadService uploads;
    public VideoUploadController(ProviderUploadService uploads) { this.uploads = uploads; }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UploadedVideo> upload(@PathVariable long id, @RequestParam String provider, @RequestParam String title,
            @RequestParam(defaultValue = "false") boolean publicAccess, @RequestParam(defaultValue = "false") boolean forKids,
            @RequestPart MultipartFile file) {
        return ApiResponse.success("Video submitted to the provider", uploads.upload(id, provider, title, publicAccess, forKids, file));
    }
}
