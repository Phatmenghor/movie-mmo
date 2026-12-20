package com.movie.features.masterdata.dto.filter;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class MovieQuery {
    @Size(max = 200)
    String q;

    @Positive Long category;
    @Positive Long movieType;
    @Positive Long group;

    @Pattern(regexp = "latest|rating")
    String sort;

    @Min(0)
    @Max(100000)
    Integer page;

    public MovieQuery(
            String q, Long category, Long movieType, Long group, String sort, Integer page) {
        this.q = q == null ? "" : q;
        this.category = category;
        this.movieType = movieType;
        this.group = group;
        this.sort = sort == null ? "latest" : sort;
        this.page = page == null ? 0 : page;
    }

    public boolean firstUnfilteredPage() {
        return q.isBlank()
                && category == null
                && movieType == null
                && group == null
                && sort.equals("latest")
                && page == 0;
    }
}
