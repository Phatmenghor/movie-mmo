package com.movie.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.public-cache")
public record PublicCacheProperties(@DefaultValue("90") long ttlSeconds) {}
