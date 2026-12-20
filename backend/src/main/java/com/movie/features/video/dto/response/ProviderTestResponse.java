package com.movie.features.video.dto.response;

import lombok.Value;

@Value
public class ProviderTestResponse {
    boolean ok;
    String code;
    ProviderResponse provider;
}
