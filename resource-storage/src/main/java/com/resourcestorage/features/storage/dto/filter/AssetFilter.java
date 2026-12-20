package com.resourcestorage.features.storage.dto.filter;

import com.resourcestorage.shared.constant.MediaNames;
import com.resourcestorage.shared.dto.filter.BaseFilterRequest;

import jakarta.validation.constraints.Pattern;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class AssetFilter extends BaseFilterRequest {
    @Pattern(regexp = MediaNames.CATEGORY)
    private String category;
}
