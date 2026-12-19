package com.movie.features.catalog.controller;

import com.movie.features.catalog.dto.CatalogDtos.*;
import com.movie.features.catalog.service.CatalogService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping({"/admin/session", "/admin/media/upload-session"})
    public Map<String, Object> session(Authentication actor) {
        return service.session(actor);
    }

    @PostMapping("/ads/{id}/{event:impression|click}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void event(@PathVariable long id, @PathVariable String event) {
        service.event(id, event);
    }

    @GetMapping("/admin/movies")
    public List<Map<String, Object>> adminMovies() {
        return service.adminMovies();
    }

    @PostMapping("/admin/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createMovie(@RequestBody Movie movie) {
        return service.createMovie(movie);
    }

    @PutMapping("/admin/movies/{id}")
    public Map<String, Object> updateMovie(@PathVariable long id, @RequestBody Movie movie) {
        return service.updateMovie(id, movie);
    }

    @DeleteMapping("/admin/movies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMovie(@PathVariable long id) {
        service.deleteMovie(id);
    }

    @GetMapping("/admin/genres")
    public List<Map<String, Object>> adminGenres() {
        return service.adminGenres();
    }

    @PostMapping("/admin/genres")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createGenre(@RequestBody Genre genre) {
        return service.createGenre(genre);
    }

    @PutMapping("/admin/genres/{id}")
    public Map<String, Object> updateGenre(@PathVariable long id, @RequestBody Genre genre) {
        return service.updateGenre(id, genre);
    }

    @DeleteMapping("/admin/genres/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGenre(@PathVariable long id) {
        service.deleteGenre(id);
    }

    @GetMapping("/admin/ads")
    public List<Map<String, Object>> adminAds() {
        return service.adminAds();
    }

    @GetMapping("/admin/ads/settings")
    public Map<String, Boolean> settings() {
        return service.settings();
    }

    @PutMapping("/admin/ads/settings")
    public Map<String, Boolean> updateSettings(@RequestBody Map<String, Boolean> settings) {
        return service.updateSettings(settings);
    }

    @PostMapping("/admin/ads")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createAd(@RequestBody Ad ad) {
        return service.createAd(ad);
    }

    @PutMapping("/admin/ads/{id}")
    public Map<String, Object> updateAd(@PathVariable long id, @RequestBody Ad ad) {
        return service.updateAd(id, ad);
    }

    @DeleteMapping("/admin/ads/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAd(@PathVariable long id) {
        service.deleteAd(id);
    }

}
