package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.Pattern;

import com.movie.shared.dto.BaseFilterRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CatalogFilter extends BaseFilterRequest {
    @Pattern(regexp = "en|km")
    private String locale = "en";
}
