package com.movie.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.media")
public record MediaIntegrationProperties(
        @DefaultValue("http://localhost:8390") String middlewareUrl, String key) {}
