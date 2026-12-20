package com.movie.features.catalog.service;

import com.movie.features.catalog.dto.CatalogDtos.*;
import java.util.List;

public interface PublicCatalogService {
    List<MovieResponse> movies(MovieQuery query);
    HomeResponse home();
    MovieResponse movie(long id);
    List<GenreResponse> genres();
    List<AdResponse> ads();
}
