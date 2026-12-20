package com.resourcestorage.features.storage.specification;

import com.resourcestorage.features.storage.dto.request.AssetFilter;
import com.resourcestorage.features.storage.model.MediaAsset;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.jpa.domain.Specification;

public final class MediaAssetSpecification {
    private MediaAssetSpecification() {}

    public static Specification<MediaAsset> filter(String project, AssetFilter filter) {
        return (root, query, builder) -> {
            var matches = builder.equal(root.get("project"), project);
            if (filter.getCategory() != null) {
                matches = builder.and(matches, builder.equal(root.get("category"), filter.getCategory()));
            }
            String term = Objects.toString(filter.getSearch(), "").strip().toLowerCase(Locale.ROOT);
            if (!term.isEmpty()) {
                matches = builder.and(matches, builder.or(
                        builder.gt(builder.locate(builder.lower(root.get("path")), term), 0),
                        builder.gt(builder.locate(builder.lower(root.get("filename")), term), 0)));
            }
            return matches;
        };
    }
}
