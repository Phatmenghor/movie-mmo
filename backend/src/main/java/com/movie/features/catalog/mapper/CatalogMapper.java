package com.movie.features.catalog.mapper;

import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.models.Ad;
import com.movie.features.catalog.models.Genre;
import com.movie.features.catalog.models.Movie;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CatalogMapper {
    @Mapping(target = "public_id", source = "publicId")
    @Mapping(target = "release_year", source = "releaseYear")
    @Mapping(target = "genre_id", source = "genre.id")
    @Mapping(target = "genre", source = "genre.name")
    @Mapping(target = "genre_km", source = "genre.nameKm")
    @Mapping(target = "needs_video_migration", source = "needsVideoMigration")
    @Mapping(target = "source_count", source = "sourceCount")
    @Mapping(target = "title_km", source = "titleKm")
    @Mapping(target = "synopsis_km", source = "synopsisKm")
    @Mapping(target = "summary_en", source = "summaryEn")
    @Mapping(target = "summary_km", source = "summaryKm")
    MovieResponse movie(Movie value);

    @Mapping(target = "public_id", source = "publicId")
    @Mapping(target = "name_km", source = "nameKm")
    GenreResponse genre(Genre value);

    @Mapping(target = "public_id", source = "publicId")
    @Mapping(target = "title_km", source = "titleKm")
    @Mapping(target = "slot_id", source = "slotId")
    @Mapping(target = "script_url", source = "scriptUrl")
    @Mapping(target = "target_url", source = "targetUrl")
    AdResponse ad(Ad value);
}
