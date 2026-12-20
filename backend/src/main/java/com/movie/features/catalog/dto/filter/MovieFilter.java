package com.movie.features.catalog.dto.filter;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public final class MovieFilter extends CatalogFilter {
    @Positive private Long genreId;

    @Pattern(regexp = "PUBLISHED|DRAFT")
    private String status;
}
