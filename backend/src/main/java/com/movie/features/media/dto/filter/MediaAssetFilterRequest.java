package com.movie.features.media.dto.filter;

import com.movie.features.media.constant.MediaHttp;
import com.movie.shared.dto.filter.BaseFilterRequest;

import jakarta.validation.constraints.Pattern;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MediaAssetFilterRequest extends BaseFilterRequest {
    @Pattern(regexp = MediaHttp.CATEGORY_PATTERN)
    private String category;
}
