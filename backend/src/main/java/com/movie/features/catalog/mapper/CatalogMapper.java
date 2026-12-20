package com.movie.features.catalog.mapper;

import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.models.Ad;
import com.movie.features.catalog.models.Genre;
import com.movie.features.catalog.models.Movie;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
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

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "synopsis", source = "synopsis")
    @Mapping(target = "releaseYear", source = "request.release_year")
    @Mapping(target = "rating", source = "request.rating")
    @Mapping(target = "genre", source = "genre")
    @Mapping(target = "featured", source = "request.featured")
    @Mapping(target = "trending", source = "request.trending")
    @Mapping(target = "published", source = "request.published")
    @Mapping(target = "poster", source = "poster")
    @Mapping(target = "backdrop", source = "backdrop")
    @Mapping(target = "thumbnail", source = "thumbnail")
    @Mapping(target = "titleKm", source = "titleKm")
    @Mapping(target = "synopsisKm", source = "synopsisKm")
    @Mapping(target = "summaryEn", source = "summaryEn")
    @Mapping(target = "summaryKm", source = "summaryKm")
    void updateMovie(
            com.movie.features.catalog.dto.request.Movie request,
            String title,
            String synopsis,
            Genre genre,
            String poster,
            String backdrop,
            String thumbnail,
            String titleKm,
            String synopsisKm,
            String summaryEn,
            String summaryKm,
            @MappingTarget Movie movie);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "nameKm", source = "nameKm")
    @Mapping(target = "image", source = "image")
    void updateGenre(String name, String nameKm, String image, @MappingTarget Genre genre);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "titleKm", source = "titleKm")
    @Mapping(target = "slotId", source = "slotId")
    @Mapping(target = "placement", source = "placement")
    @Mapping(target = "banner", source = "banner")
    @Mapping(target = "scriptUrl", source = "scriptUrl")
    @Mapping(target = "targetUrl", source = "targetUrl")
    @Mapping(target = "enabled", source = "enabled")
    void updateAd(
            String title,
            String titleKm,
            String slotId,
            String placement,
            String banner,
            String scriptUrl,
            String targetUrl,
            boolean enabled,
            @MappingTarget Ad ad);
}
