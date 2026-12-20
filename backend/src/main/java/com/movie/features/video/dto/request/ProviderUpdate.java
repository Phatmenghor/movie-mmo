package com.movie.features.video.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Value;

import java.util.List;

@Value
public class ProviderUpdate {
    Boolean enabled;

    @Min(1)
    @Max(1000)
    Integer priority;

    @Size(max = 50)
    String display_name;

    Boolean manual_upload_enabled;

    @Size(max = 20)
    List<@NotBlank @Size(max = 300) String> allowed_origins;
}
