package com.movie.features.catalog.service;

import com.movie.features.catalog.dto.request.MovieQuery;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.HomeResponse;
import java.util.List;

public interface PublicCatalogService {
    List<MovieResponse> movies(MovieQuery query);
    HomeResponse home();
    MovieResponse movie(long id);
    List<GenreResponse> genres();
    List<AdResponse> ads();
}
