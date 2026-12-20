package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.filter.MovieFilter;
import com.movie.features.masterdata.dto.request.Movie;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.shared.dto.PaginationResponse;

public interface CatalogService {
    PaginationResponse<MovieResponse> searchMovies(MovieFilter filter);

    MovieResponse getMovie(long id);

    MovieResponse createMovie(Movie movie);

    MovieResponse updateMovie(long id, Movie movie);

    MovieResponse deleteMovie(long id);
}
