package com.movie.features.masterdata.dto.filter;

import com.fasterxml.jackson.annotation.JsonAlias;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import lombok.Data;

@Data
public final class MovieFilter {
    @Size(max = 100, message = "Search text is too long")
    private String search = "";

    @Min(value = 1, message = "Page number must be at least 1")
    private Integer pageNo = 1;

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size cannot exceed 100")
    private Integer pageSize = 15;

    @Size(max = 40)
    @Pattern(regexp = "^[A-Za-z0-9_.]*$", message = "Invalid sort field")
    @JsonAlias("sortField")
    private String sortBy = "createdAt";

    @Pattern(regexp = "^(?i)(ASC|DESC)?$", message = "Sort direction must be ASC or DESC")
    @JsonAlias("sortOrder")
    private String sortDirection = "DESC";

    @Pattern(regexp = "en|km")
    private String locale = "en";

    @Positive private Long categoryId;
    @Positive private Long movieTypeId;
    @Positive private Long groupId;
}
