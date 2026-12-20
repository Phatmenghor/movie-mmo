package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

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
