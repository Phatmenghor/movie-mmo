package com.movie.features.catalog.service;

import com.movie.features.catalog.dto.CatalogDtos.*;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;

public interface CatalogService {
    Map<String, Object> session(Authentication actor);
    void event(long id, String event);
    List<Map<String, Object>> adminMovies();
    Map<String, Object> createMovie(Movie movie);
    Map<String, Object> updateMovie(long id, Movie movie);
    void deleteMovie(long id);
    List<Map<String, Object>> adminGenres();
    Map<String, Object> createGenre(Genre genre);
    Map<String, Object> updateGenre(long id, Genre genre);
    void deleteGenre(long id);
    List<Map<String, Object>> adminAds();
    Map<String, Boolean> settings();
    Map<String, Boolean> updateSettings(Map<String, Boolean> settings);
    Map<String, Object> createAd(Ad ad);
    Map<String, Object> updateAd(long id, Ad ad);
    void deleteAd(long id);
}
