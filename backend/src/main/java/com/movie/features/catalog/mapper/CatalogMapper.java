package com.movie.features.catalog.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.catalog.dto.CatalogDtos.*;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CatalogMapper {
    private final ObjectMapper mapper;
    public CatalogMapper(ObjectMapper mapper) { this.mapper = mapper; }

    public MovieResponse movie(Map<String, Object> row) { return mapper.convertValue(row, MovieResponse.class); }
    public GenreResponse genre(Map<String, Object> row) { return mapper.convertValue(row, GenreResponse.class); }
    public AdResponse ad(Map<String, Object> row) { return mapper.convertValue(row, AdResponse.class); }
}
