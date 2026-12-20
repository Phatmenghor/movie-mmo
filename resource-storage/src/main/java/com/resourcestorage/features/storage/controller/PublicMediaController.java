package com.resourcestorage.features.storage.controller;

import com.resourcestorage.features.storage.component.ImageDelivery;
import com.resourcestorage.features.storage.dto.request.ImageQuery;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.util.UUID;

@RestController
@RequestMapping("/media")
@RequiredArgsConstructor
public class PublicMediaController {
    private final ImageDelivery images;

    @GetMapping("/files/{project}/{month}/{category}/{id}")
    @Operation(
            summary = "Read a stored JPEG in small or large size",
            security = {})
    public ResponseEntity<Resource> image(
            @PathVariable String project,
            @PathVariable String month,
            @PathVariable String category,
            @PathVariable UUID id,
            @Valid @ModelAttribute ImageQuery query,
            WebRequest request) {
        return images.deliver(
                new ImageReadRequest(
                        "/media/files/" + project + "/" + month + "/" + category + "/" + id,
                        query.variant()),
                request);
    }

    @GetMapping("/images/{category}/{id}")
    public ResponseEntity<Resource> legacyImage(
            @PathVariable String category,
            @PathVariable UUID id,
            @Valid @ModelAttribute ImageQuery query,
            WebRequest request) {
        return images.deliver(
                new ImageReadRequest("/media/images/" + category + "/" + id, query.variant()),
                request);
    }

    @GetMapping("/photos/{file}")
    public ResponseEntity<Resource> legacyPhoto(
            @PathVariable String file,
            @Valid @ModelAttribute ImageQuery query,
            WebRequest request) {
        return images.deliver(
                new ImageReadRequest("/media/photos/" + file, query.variant()), request);
    }
}
