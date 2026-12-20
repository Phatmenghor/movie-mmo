package com.movie.features.media.controller;

import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.movie.features.media.service.MediaReferences;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
public class MediaGateway {
    private final MediaReferences media;

    @PostMapping(value = {"/api/v1/media/upload", "/api/v1/media/{project}/upload"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('MEDIA_CREATE')")
    public ResponseEntity<byte[]> upload(@PathVariable(required = false) String project, @RequestPart("file") MultipartFile file,
            @RequestParam String category, @RequestParam(required = false) String variants) {
        return upload(project, "/upload", "file", List.of(file), category, variants);
    }

    @PostMapping(value = {"/api/v1/media/upload-multiple", "/api/v1/media/{project}/upload-multiple"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('MEDIA_CREATE')")
    public ResponseEntity<byte[]> uploadMultiple(@PathVariable(required = false) String project, @RequestPart("files") List<MultipartFile> files,
            @RequestParam String category, @RequestParam(required = false) String variants) {
        return upload(project, "/upload-multiple", "files", files, category, variants);
    }

    private ResponseEntity<byte[]> upload(String project, String endpoint, String part, List<MultipartFile> files,
            String category, String variants) {
        requireProject(project);
        if (files.size() > 12 || files.stream().mapToLong(MultipartFile::getSize).sum() > 120L * 1024 * 1024)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Media upload exceeds the request limit");
        var body = new MultipartBodyBuilder();
        body.part("category", category);
        if (variants != null) body.part("variants", variants);
        files.forEach(file -> body.part(part, file.getResource()));
        return media.forward(HttpMethod.POST, endpoint, body.build(), MediaType.MULTIPART_FORM_DATA);
    }

    @PostMapping("/api/v1/admin/media/all")
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ResponseEntity<byte[]> list(@RequestBody JsonNode filter) {
        return media.forward(HttpMethod.POST, "/all", filter, MediaType.APPLICATION_JSON);
    }

    @PostMapping({"/api/v1/media/all", "/api/v1/media/{project}/all"})
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ResponseEntity<byte[]> listProject(@PathVariable(required = false) String project, @RequestBody JsonNode filter) {
        requireProject(project);
        return list(filter);
    }

    @GetMapping("/api/v1/admin/storage")
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ResponseEntity<byte[]> status() {
        return media.forward(HttpMethod.GET, "/storage", null, null);
    }

    @DeleteMapping({"/api/v1/media/{id}", "/api/v1/media/{project}/{id}"})
    @PreAuthorize("hasAuthority('MEDIA_DELETE')")
    public ResponseEntity<byte[]> delete(@PathVariable(required = false) String project, @PathVariable UUID id) {
        requireProject(project);
        return media.forward(HttpMethod.DELETE, "/" + id, null, null);
    }

    private void requireProject(String project) {
        if (project != null && !media.project().equals(project)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }
}
