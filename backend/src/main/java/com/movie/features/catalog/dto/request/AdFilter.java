package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.Pattern;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public final class AdFilter extends CatalogFilter {
    @Pattern(regexp = "ENABLED|DISABLED") private String status;
}
