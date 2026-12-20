package com.movie.features.catalog.service.impl;

import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.core.type.TypeReference;
import com.movie.features.catalog.dto.request.MovieQuery;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.HomeResponse;
import com.movie.features.catalog.repository.CatalogRepository;
import com.movie.features.catalog.service.PublicCache;
import com.movie.features.catalog.service.PublicCatalogService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service

@RequiredArgsConstructor
public class PublicCatalogServiceImpl implements PublicCatalogService {
    private final CatalogRepository catalog;
    private final PublicCache cache;

    public List<MovieResponse> movies(MovieQuery query) {
        return query.firstUnfilteredPage() ? cache.read("latest", new TypeReference<>() {}, () -> catalog.movies(query)) : catalog.movies(query);
    }
    public HomeResponse home() { return cache.read("home", new TypeReference<>() {}, catalog::home); }
    public MovieResponse movie(long id) { return cache.read("movie:" + id, new TypeReference<>() {}, () -> catalog.movie(id)); }
    public List<GenreResponse> genres() { return cache.read("genres", new TypeReference<>() {}, catalog::genres); }
    public List<AdResponse> ads() { return cache.read("ads", new TypeReference<>() {}, catalog::ads); }
}
