package com.movie.features.auth.specification;

import com.movie.features.auth.dto.filter.UserFilterRequest;
import com.movie.features.auth.models.User;
import com.movie.global.specification.BaseSpecification;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Active records with optional role and account-status filters and the reference email/name search.
 */
public final class UserSpecification extends BaseSpecification {
    private UserSpecification() {}

    public static Specification<User> filter(UserFilterRequest filter) {
        Boolean enabled =
                switch (filter.getStatus() == null ? "" : filter.getStatus()) {
                    case "ACTIVE" -> true;
                    case "INACTIVE" -> false;
                    case "" -> null;
                    default ->
                            throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST, "Unknown account status");
                };
        Specification<User> specification =
                BaseSpecification.<User>active()
                        .and(codeIfPresent("role", filter.getRole()))
                        .and(equalIfPresent("enabled", enabled))
                        .and(search(filter.getSearch(), "email", "displayName"));
        if (filter.getAuthProvider() != null && !"LOCAL".equals(filter.getAuthProvider())) {
            return specification.and((root, query, builder) -> builder.disjunction());
        }
        return specification;
    }
}
