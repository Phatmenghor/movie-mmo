package com.movie.features.video.specification;

import com.movie.features.video.models.VideoProvider;

import org.springframework.data.jpa.domain.Specification;

public final class VideoProviderSpecification {
    private VideoProviderSpecification() {}

    public static Specification<VideoProvider> enabled() {
        return (root, query, builder) -> builder.isTrue(root.get("enabled"));
    }

    public static Specification<VideoProvider> byCode(String code) {
        return (root, query, builder) -> builder.equal(root.get("providerCode"), code);
    }
}
