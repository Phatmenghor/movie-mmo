package com.movie.features.catalog.service;

import com.movie.features.catalog.dto.filter.AdFilter;
import com.movie.features.catalog.dto.filter.CatalogFilter;
import com.movie.features.catalog.dto.filter.MovieFilter;
import com.movie.features.catalog.dto.request.Ad;
import com.movie.features.catalog.dto.request.AdsSettingsRequest;
import com.movie.features.catalog.dto.request.Genre;
import com.movie.features.catalog.dto.request.Movie;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.AdsSettingsResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.global.dto.PaginationResponse;

public interface CatalogService {
    void event(long id, String event);

    PaginationResponse<MovieResponse> searchMovies(MovieFilter filter);

    MovieResponse createMovie(Movie movie);

    MovieResponse updateMovie(long id, Movie movie);

    MovieResponse deleteMovie(long id);

    PaginationResponse<GenreResponse> searchGenres(CatalogFilter filter);

    GenreResponse createGenre(Genre genre);

    GenreResponse updateGenre(long id, Genre genre);

    GenreResponse deleteGenre(long id);

    PaginationResponse<AdResponse> searchAds(AdFilter filter);

    AdsSettingsResponse settings();

    AdsSettingsResponse updateSettings(AdsSettingsRequest settings);

    AdResponse createAd(Ad ad);

    AdResponse updateAd(long id, Ad ad);

    AdResponse deleteAd(long id);
}
