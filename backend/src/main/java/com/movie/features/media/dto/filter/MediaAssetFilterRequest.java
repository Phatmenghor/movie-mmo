package com.movie.features.media.dto.filter;

import com.movie.shared.dto.filter.BaseFilterRequest;

import jakarta.validation.constraints.Pattern;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MediaAssetFilterRequest extends BaseFilterRequest {
    public static final String CATEGORY = "[A-Za-z0-9][A-Za-z0-9_-]{0,31}";

    @Pattern(regexp = CATEGORY)
    private String category;
}
