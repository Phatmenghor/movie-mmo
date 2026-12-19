package com.movie.features.video.controller;

import com.movie.features.video.dto.VideoDtos.*;
import com.movie.features.video.service.VideoService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Dailymotion, Rumble and PeerTube: provider configuration, per-movie sources, health and playback events. */
@RestController
@RequestMapping({"/api", "/api/v1"})
public class VideoController {
    private final VideoService service;

    public VideoController(VideoService service) {
        this.service = service;
    }

    @GetMapping("/admin/providers")
    public List<Map<String, Object>> providers() {
        return service.providers();
    }

    @GetMapping("/admin/providers/health")
    public List<Map<String, Object>> health() {
        return service.health();
    }

    @PutMapping("/admin/providers/{id}")
    public Map<String, Object> updateProvider(@PathVariable long id, @RequestBody ProviderUpdate update) {
        return service.updateProvider(id, update);
    }

    @PostMapping("/admin/providers/{id}/test")
    public Map<String, Object> testProvider(@PathVariable long id) {
        return service.testProvider(id);
    }

    @PostMapping("/admin/sources/validate")
    public Map<String, Object> validate(@RequestBody Validate request) {
        return service.validate(request);
    }

    @GetMapping("/admin/movies/{id}/sources")
    public List<Map<String, Object>> adminSources(@PathVariable long id) {
        return service.adminSources(id);
    }

    @PostMapping("/admin/movies/{id}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addSource(@PathVariable long id, @RequestBody SourceInput input) {
        return service.addSource(id, input);
    }

    @PutMapping("/admin/movies/{id}/sources/{sourceId}")
    public Map<String, Object> updateSource(@PathVariable long id, @PathVariable long sourceId, @RequestBody SourceInput input) {
        return service.updateSource(id, sourceId, input);
    }

    @PostMapping("/admin/movies/{id}/sources/{sourceId}/verify")
    public Map<String, Object> verifySource(@PathVariable long id, @PathVariable long sourceId) {
        return service.verifySource(id, sourceId);
    }

    @DeleteMapping("/admin/movies/{id}/sources/{sourceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSource(@PathVariable long id, @PathVariable long sourceId) {
        service.deleteSource(id, sourceId);
    }

    @GetMapping("/movies/{id}/sources")
    public JsonNode publicSources(@PathVariable long id) {
        return service.publicSources(id);
    }

    @PostMapping("/playback/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void playbackEvent(@RequestBody PlaybackEvent event, HttpServletRequest request) {
        service.playbackEvent(event, request);
    }
}
