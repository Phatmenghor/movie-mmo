package com.movie.features.catalog.dto.response;

import java.util.List;

public record HomeResponse(List<MovieResponse> featured, List<MovieResponse> trending, List<MovieResponse> latest, List<MovieResponse> top) {}
