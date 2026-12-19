package com.movie.features.catalog.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.features.catalog.repository.CatalogRepository;
import com.movie.features.catalog.service.PublicCache;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class PublicCatalog {
    private final CatalogRepository catalog;
    private final PublicCache cache;

    public PublicCatalog(CatalogRepository catalog, PublicCache cache) {
        this.catalog = catalog;
        this.cache = cache;
    }

    @GetMapping("/movies")
    Object movies(@RequestParam(defaultValue = "") String q,
                  @RequestParam(required = false) Long genre,
                  @RequestParam(defaultValue = "latest") String sort,
                  @RequestParam(defaultValue = "0") int page) {
        if (!q.isBlank() || genre != null || page != 0 || !sort.equals("latest"))
            return catalog.movies(q, genre, sort, page);
        return cache.read("latest", () -> catalog.movies("", null, "latest", 0));
    }

    @GetMapping("/movies/home")
    JsonNode home() { return cache.read("home", catalog::home); }

    @GetMapping("/movies/{id}")
    JsonNode movie(@PathVariable long id) { return cache.read("movie:" + id, () -> catalog.movie(id)); }

    @GetMapping("/genres")
    JsonNode genres() { return cache.read("genres", catalog::genres); }

    @GetMapping("/ads")
    JsonNode ads() { return cache.read("ads", catalog::ads); }
}
