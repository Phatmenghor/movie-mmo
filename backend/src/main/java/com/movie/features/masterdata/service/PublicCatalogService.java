package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.filter.MovieQuery;
import com.movie.features.masterdata.dto.response.CategoryResponse;
import com.movie.features.masterdata.dto.response.HomeResponse;
import com.movie.features.masterdata.dto.response.MovieGroupResponse;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.dto.response.MovieTypeResponse;

import java.util.List;

public interface PublicCatalogService {
    List<MovieResponse> movies(MovieQuery query);

    HomeResponse home(Long category, Long movieType, Long group);

    MovieResponse movie(long id);

    List<CategoryResponse> categories();

    List<MovieTypeResponse> movieTypes();

    List<MovieGroupResponse> groups();
}
