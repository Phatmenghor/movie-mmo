package com.movie.features.masterdata.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.movie.features.masterdata.dto.filter.MovieQuery;
import com.movie.features.masterdata.dto.response.CategoryResponse;
import com.movie.features.masterdata.dto.response.HomeResponse;
import com.movie.features.masterdata.dto.response.MovieGroupResponse;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.dto.response.MovieTypeResponse;
import com.movie.features.masterdata.repository.CatalogRepository;
import com.movie.features.masterdata.service.CategoryService;
import com.movie.features.masterdata.service.MovieGroupService;
import com.movie.features.masterdata.service.MovieTypeService;
import com.movie.features.masterdata.service.PublicCache;
import com.movie.features.masterdata.service.PublicCatalogService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PublicCatalogServiceImpl implements PublicCatalogService {
    private final CatalogRepository catalog;
    private final PublicCache cache;
    private final CategoryService categories;
    private final MovieTypeService movieTypes;
    private final MovieGroupService groups;

    public List<MovieResponse> movies(MovieQuery query) {
        return query.firstUnfilteredPage()
                ? cache.read("latest", new TypeReference<>() {}, () -> catalog.movies(query))
                : catalog.movies(query);
    }

    public HomeResponse home(Long category, Long movieType, Long group) {
        if (category == null && movieType == null && group == null) {
            return cache.read(
                    "home", new TypeReference<>() {}, () -> catalog.home(null, null, null));
        }
        return catalog.home(category, movieType, group);
    }

    public MovieResponse movie(long id) {
        return cache.read("movie:" + id, new TypeReference<>() {}, () -> catalog.findMovie(id));
    }

    public List<CategoryResponse> categories() {
        return cache.read("categories", new TypeReference<>() {}, categories::published);
    }

    public List<MovieTypeResponse> movieTypes() {
        return cache.read("movie-types", new TypeReference<>() {}, movieTypes::published);
    }

    public List<MovieGroupResponse> groups() {
        return cache.read("groups", new TypeReference<>() {}, groups::published);
    }
}
