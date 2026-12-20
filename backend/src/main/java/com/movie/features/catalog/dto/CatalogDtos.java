package com.movie.features.catalog.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.movie.shared.dto.BaseFilterRequest;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.Data;
import lombok.EqualsAndHashCode;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record Genre(@NotBlank @Size(max = 80) String name, @Size(max = 80) String name_km, @Size(max = 2048) String image) {}

    public record Movie(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 12000) String synopsis,
                        @NotNull @Min(1888) @Max(2200) Integer release_year, @NotNull @DecimalMin("0") @DecimalMax("10") BigDecimal rating,
                        @Positive Long genre_id, boolean featured, boolean trending, boolean published,
                        @Size(max = 2048) String poster, @Size(max = 2048) String backdrop, @Size(max = 2048) String thumbnail,
                        @Size(max = 200) String title_km, @Size(max = 12000) String synopsis_km,
                        @Size(max = 1000) String summary_en, @Size(max = 1000) String summary_km) {}

    public record Ad(@NotBlank @Size(max = 150) String title, @NotBlank @Size(max = 100) String slot_id,
                     @NotBlank @Pattern(regexp = "header|sidebar|inline") String placement, @Size(max = 2048) String banner,
                     @Size(max = 2048) String script_url, @Size(max = 2048) String target_url, boolean enabled,
                     @Size(max = 150) String title_km) {}

    public record AdsSettingsRequest(@NotNull Boolean enabled) {}
    public record AdsSettingsResponse(boolean enabled) {}

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class CatalogFilter extends BaseFilterRequest {
        @Pattern(regexp = "en|km")
        private String locale = "en";
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static final class MovieFilter extends CatalogFilter {
        @Positive private Long genreId;
        @Pattern(regexp = "PUBLISHED|DRAFT") private String status;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static final class AdFilter extends CatalogFilter {
        @Pattern(regexp = "ENABLED|DISABLED") private String status;
    }

    public record MovieQuery(@Size(max = 200) String q, @Positive Long genre,
                             @Pattern(regexp = "latest|rating|trending") String sort,
                             @Min(0) @Max(100000) Integer page) {
        public MovieQuery {
            if (q == null) q = "";
            if (sort == null) sort = "latest";
            if (page == null) page = 0;
        }
        public boolean firstUnfilteredPage() { return q.isBlank() && genre == null && sort.equals("latest") && page == 0; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MovieResponse(long id, UUID public_id, String title, String synopsis, int release_year, BigDecimal rating,
                                Long genre_id, String genre, String genre_km, boolean featured, boolean trending,
                                boolean published, String poster, String backdrop, String thumbnail, boolean needs_video_migration,
                                long source_count, String title_km, String synopsis_km, String summary_en, String summary_km) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GenreResponse(long id, UUID public_id, String name, String name_km, String image) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AdResponse(long id, UUID public_id, String title, String title_km, String slot_id, String placement,
                             String banner, String script_url, String target_url, boolean enabled, long impressions, long clicks) {}

    public record HomeResponse(List<MovieResponse> featured, List<MovieResponse> trending, List<MovieResponse> latest, List<MovieResponse> top) {}
}
