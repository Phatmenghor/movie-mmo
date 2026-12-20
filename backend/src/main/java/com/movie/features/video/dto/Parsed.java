package com.movie.features.video.dto;

import lombok.Value;

@Value
public class Parsed {
    String provider;
    String externalId;
    String embedUrl;
    String sourceUrl;
}
