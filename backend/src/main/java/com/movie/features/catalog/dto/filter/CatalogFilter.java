package com.movie.features.catalog.dto.filter;

import com.movie.shared.dto.filter.BaseFilterRequest;

import jakarta.validation.constraints.Pattern;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CatalogFilter extends BaseFilterRequest {
    @Pattern(regexp = "en|km")
    private String locale = "en";
}
