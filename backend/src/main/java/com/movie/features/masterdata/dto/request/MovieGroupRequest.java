package com.movie.features.masterdata.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Data;

@Data
public class MovieGroupRequest {
    @NotBlank
    @Size(max = 120)
    private String name;

    @Size(max = 120)
    private String name_km;

    @Size(max = 500)
    private String description;

    private Integer sort_order;

    @Pattern(regexp = "ACTIVE|INACTIVE")
    private String status;
}
