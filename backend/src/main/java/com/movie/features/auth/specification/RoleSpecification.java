package com.movie.features.auth.specification;

import com.movie.features.auth.dto.filter.RoleFilterRequest;
import com.movie.features.auth.models.Role;
import com.movie.global.specification.BaseSpecification;

import org.springframework.data.jpa.domain.Specification;

public final class RoleSpecification extends BaseSpecification {
    private RoleSpecification() {}

    public static Specification<Role> filter(RoleFilterRequest filter) {
        return BaseSpecification.<Role>active()
                .and(search(filter.getSearch(), "name", "code", "description"));
    }
}
