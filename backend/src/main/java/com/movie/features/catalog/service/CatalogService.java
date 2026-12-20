package com.movie.features.catalog.service;

import com.movie.features.catalog.dto.CatalogDtos.*;
import com.movie.shared.dto.PaginationResponse;

public interface CatalogService {
    void event(long id, String event);
    PaginationResponse<MovieResponse> searchMovies(MovieFilter filter);
    MovieResponse createMovie(Movie movie);
    MovieResponse updateMovie(long id, Movie movie);
    void deleteMovie(long id);
    PaginationResponse<GenreResponse> searchGenres(CatalogFilter filter);
    GenreResponse createGenre(Genre genre);
    GenreResponse updateGenre(long id, Genre genre);
    void deleteGenre(long id);
    PaginationResponse<AdResponse> searchAds(AdFilter filter);
    AdsSettingsResponse settings();
    AdsSettingsResponse updateSettings(AdsSettingsRequest settings);
    AdResponse createAd(Ad ad);
    AdResponse updateAd(long id, Ad ad);
    void deleteAd(long id);
}
