package com.movie.features.catalog.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.movie.features.catalog.dto.CatalogDtos.*;
import com.movie.features.catalog.repository.CatalogRepository;
import com.movie.features.catalog.service.PublicCache;
import com.movie.features.catalog.service.PublicCatalogService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PublicCatalogServiceImpl implements PublicCatalogService {
    private final CatalogRepository catalog;
    private final PublicCache cache;

    public PublicCatalogServiceImpl(CatalogRepository catalog, PublicCache cache) {
        this.catalog = catalog;
        this.cache = cache;
    }

    public List<MovieResponse> movies(MovieQuery query) {
        return query.firstUnfilteredPage() ? cache.read("latest", new TypeReference<>() {}, () -> catalog.movies(query)) : catalog.movies(query);
    }
    public HomeResponse home() { return cache.read("home", new TypeReference<>() {}, catalog::home); }
    public MovieResponse movie(long id) { return cache.read("movie:" + id, new TypeReference<>() {}, () -> catalog.movie(id)); }
    public List<GenreResponse> genres() { return cache.read("genres", new TypeReference<>() {}, catalog::genres); }
    public List<AdResponse> ads() { return cache.read("ads", new TypeReference<>() {}, catalog::ads); }
}
