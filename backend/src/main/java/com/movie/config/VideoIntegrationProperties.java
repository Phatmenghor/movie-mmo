package com.movie.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.video")
public record VideoIntegrationProperties(
        @DefaultValue Dailymotion dailymotion,
        @DefaultValue PeerTube peertube,
        @DefaultValue Playback playback,
        @DefaultValue Upload upload) {

    public record Dailymotion(
            @DefaultValue("") String clientId,
            @DefaultValue("") String clientSecret,
            @DefaultValue("") String playerId,
            @DefaultValue("") String profileId) {}

    public record PeerTube(
            @DefaultValue("") String instanceUrl,
            @DefaultValue("") String allowedOrigins,
            @DefaultValue("") String uploadToken,
            @DefaultValue("0") int uploadChannel) {}

    public record Playback(
            @DefaultValue("15000") int readinessTimeoutMs, @DefaultValue("1") int maxRetries) {}

    public record Upload(@DefaultValue("-1") long maxBytes) {}
}
