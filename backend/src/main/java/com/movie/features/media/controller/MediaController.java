package com.movie.features.media.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.features.media.service.MediaService;
import java.io.IOException;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/admin", "/api/v1/admin"})
public class MediaController {
    private final MediaService service;
    public MediaController(MediaService service) { this.service = service; }

    @GetMapping("/media")
    public JsonNode mediaAssets() throws IOException { return service.mediaAssets(); }

    @GetMapping("/storage")
    public Map<String, Object> storage() throws IOException { return service.storage(); }
}
