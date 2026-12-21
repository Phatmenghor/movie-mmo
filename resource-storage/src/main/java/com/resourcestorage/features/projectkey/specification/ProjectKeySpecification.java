package com.resourcestorage.features.projectkey.specification;

import com.resourcestorage.features.projectkey.dto.filter.ProjectKeyFilterRequest;
import com.resourcestorage.features.projectkey.model.ProjectKeyEntity;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class ProjectKeySpecification {

    private ProjectKeySpecification() {}

    public static Specification<ProjectKeyEntity> filter(ProjectKeyFilterRequest filter) {
        return (root, query, builder) -> {
            var matches = builder.isFalse(root.get("isDeleted"));

            if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
                String search = filter.getSearch().toLowerCase(Locale.ROOT);
                var code = builder.lower(root.get("code"));
                var name = builder.lower(root.get("name"));

                matches =
                        builder.and(
                                matches,
                                builder.or(
                                        builder.gt(builder.locate(code, search), 0),
                                        builder.gt(builder.locate(name, search), 0)));
            }

            if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
                String status = filter.getStatus().toUpperCase(Locale.ROOT);
                matches =
                        builder.and(
                                matches, builder.equal(builder.upper(root.get("status")), status));
            }

            return matches;
        };
    }
}
