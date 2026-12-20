package com.movie.features.catalog.service;

import com.movie.features.catalog.dto.filter.MovieQuery;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.HomeResponse;
import com.movie.features.catalog.dto.response.MovieResponse;

import java.util.List;

public interface PublicCatalogService {
    List<MovieResponse> movies(MovieQuery query);

    HomeResponse home();

    MovieResponse movie(long id);

    List<GenreResponse> genres();

    List<AdResponse> ads();
}
