package com.resourcestorage.features.storage.specification;

import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.shared.specification.BaseSpecification;

import org.springframework.data.jpa.domain.Specification;

public final class MediaAssetSpecification extends BaseSpecification {
    private MediaAssetSpecification() {}

    public static Specification<MediaAsset> filter(String project, AssetFilter filter) {
        Specification<MediaAsset> ownedByProject =
                (root, query, cb) -> cb.equal(root.get("project"), project);
        return ownedByProject
                .and((root, query, cb) -> cb.isFalse(root.get("isDeleted")))
                .and(equalIfPresent("category", filter.getCategory()))
                .and(containsText(filter.getSearch(), "path", "filename"));
    }
}
