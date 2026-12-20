package com.movie.features.catalog.dto.filter;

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

    @Positive Long genre;

    @Pattern(regexp = "latest|rating|trending")
    String sort;

    @Min(0)
    @Max(100000)
    Integer page;

    public MovieQuery(String q, Long genre, String sort, Integer page) {
        this.q = q == null ? "" : q;
        this.genre = genre;
        this.sort = sort == null ? "latest" : sort;
        this.page = page == null ? 0 : page;
    }

    public boolean firstUnfilteredPage() {
        return q.isBlank() && genre == null && sort.equals("latest") && page == 0;
    }
}
