package com.movie.features.catalog.dto.response;

import lombok.Value;

import java.util.List;

@Value
public class HomeResponse {
    List<MovieResponse> featured;
    List<MovieResponse> trending;
    List<MovieResponse> latest;
    List<MovieResponse> top;
}
