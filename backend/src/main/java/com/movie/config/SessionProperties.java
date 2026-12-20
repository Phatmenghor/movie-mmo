package com.movie.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("jwt")
public record SessionProperties(long refreshTokenExpiration) {}
