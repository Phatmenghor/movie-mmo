package com.resourcestorage.features.storage.controller;

import lombok.RequiredArgsConstructor;
import com.resourcestorage.features.storage.dto.request.ImageQuery;
import com.resourcestorage.features.storage.service.MediaService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

@RestController
@RequestMapping("/media")
@RequiredArgsConstructor
public class PublicMediaController {
    private final MediaService media;

    @GetMapping("/files/{project}/{month}/{category}/{id}")
    @Operation(summary = "Read a stored JPEG in small or large size", security = {})
    public ResponseEntity<Resource> image(@PathVariable String project, @PathVariable String month, @PathVariable String category,
                                          @PathVariable UUID id, @Valid @ModelAttribute ImageQuery query, WebRequest request) {
        return response("/media/files/" + project + "/" + month + "/" + category + "/" + id, query, request);
    }

    @GetMapping("/images/{category}/{id}")
    public ResponseEntity<Resource> legacyImage(@PathVariable String category, @PathVariable UUID id,
                                                @Valid @ModelAttribute ImageQuery query, WebRequest request) {
        return response("/media/images/" + category + "/" + id, query, request);
    }

    @GetMapping("/photos/{file}")
    public ResponseEntity<Resource> legacyPhoto(@PathVariable String file, @Valid @ModelAttribute ImageQuery query, WebRequest request) {
        return response("/media/photos/" + file, query, request);
    }

    private ResponseEntity<Resource> response(String path, ImageQuery query, WebRequest request) {
        var image = media.read(path, query.variant());
        if (request.checkNotModified(image.etag())) return ResponseEntity.status(304).build();
        return ResponseEntity.ok().contentLength(image.length())
                .contentType(MediaType.parseMediaType(image.contentType())).eTag(image.etag())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff").body(image.resource());
    }
}
