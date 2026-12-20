package com.resourcestorage.features.projectkey.specification;

import com.resourcestorage.features.projectkey.dto.filter.ProjectFilterRequest;
import com.resourcestorage.features.projectkey.model.MediaProject;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class MediaProjectSpecification {
    private MediaProjectSpecification() {}

    public static Specification<MediaProject> filter(ProjectFilterRequest filter) {
        return (root, query, builder) -> {
            var matches = builder.conjunction();
            if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
                String search = filter.getSearch().strip().toLowerCase(Locale.ROOT);
                matches =
                        builder.and(
                                matches, builder.gt(builder.locate(root.get("code"), search), 0));
            }
            if (Boolean.TRUE.equals(filter.getActive())) {
                matches = builder.and(matches, builder.isNull(root.get("deletionRequestedAt")));
            }
            if (Boolean.FALSE.equals(filter.getActive())) {
                matches = builder.and(matches, builder.isNotNull(root.get("deletionRequestedAt")));
            }
            return matches;
        };
    }
}
