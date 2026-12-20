package com.movie.features.masterdata.mapper;

import com.movie.features.masterdata.dto.response.CategoryResponse;
import com.movie.features.masterdata.dto.response.MovieGroupResponse;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.dto.response.MovieTypeResponse;
import com.movie.features.masterdata.models.Category;
import com.movie.features.masterdata.models.Movie;
import com.movie.features.masterdata.models.MovieGroup;
import com.movie.features.masterdata.models.MovieType;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CatalogMapper {
    @Mapping(target = "id", source = "catalogId")
    @Mapping(target = "public_id", source = "id")
    @Mapping(target = "category_id", source = "category.catalogId")
    @Mapping(target = "category", source = "category.name")
    @Mapping(target = "category_km", source = "category.nameKm")
    @Mapping(target = "movie_type_id", source = "movieType.catalogId")
    @Mapping(target = "movie_type", source = "movieType.name")
    @Mapping(target = "movie_type_km", source = "movieType.nameKm")
    @Mapping(target = "group_id", source = "group.catalogId")
    @Mapping(target = "group", source = "group.name")
    @Mapping(target = "group_km", source = "group.nameKm")
    MovieResponse movie(Movie value);

    @Mapping(target = "id", source = "catalogId")
    @Mapping(target = "public_id", source = "id")
    @Mapping(target = "name_km", source = "nameKm")
    @Mapping(target = "sort_order", source = "sortOrder")
    @Mapping(target = "created_at", source = "createdAt")
    @Mapping(target = "updated_at", source = "updatedAt")
    @Mapping(target = "image_url", source = "imageUrl")
    CategoryResponse category(Category value);

    @Mapping(target = "id", source = "catalogId")
    @Mapping(target = "public_id", source = "id")
    @Mapping(target = "name_km", source = "nameKm")
    @Mapping(target = "sort_order", source = "sortOrder")
    @Mapping(target = "created_at", source = "createdAt")
    @Mapping(target = "updated_at", source = "updatedAt")
    MovieTypeResponse movieType(MovieType value);

    @Mapping(target = "id", source = "catalogId")
    @Mapping(target = "public_id", source = "id")
    @Mapping(target = "name_km", source = "nameKm")
    @Mapping(target = "sort_order", source = "sortOrder")
    @Mapping(target = "created_at", source = "createdAt")
    @Mapping(target = "updated_at", source = "updatedAt")
    MovieGroupResponse group(MovieGroup value);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "rating", source = "request.rating")
    @Mapping(target = "category", source = "category")
    @Mapping(target = "movieType", source = "movieType")
    @Mapping(target = "group", source = "group")
    void updateMovie(
            com.movie.features.masterdata.dto.request.Movie request,
            String title,
            Category category,
            MovieType movieType,
            MovieGroup group,
            @MappingTarget Movie movie);
}
