package com.movie;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.movie.config.VideoIntegrationProperties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

class VideoIntegrationPropertiesTest {
    private ConfigurableApplicationContext context(String... properties) {
        return new SpringApplicationBuilder(VideoConfig.class)
                .web(WebApplicationType.NONE)
                .logStartupInfo(false)
                .run(properties);
    }

    @Test
    void bindsDefaultsFromApplicationConfiguration() {
        try (var running = context()) {
            var properties = running.getBean(VideoIntegrationProperties.class);
            assertEquals(
                    new VideoIntegrationProperties.Dailymotion("", "", "", ""),
                    properties.dailymotion());
            assertEquals(
                    new VideoIntegrationProperties.PeerTube("", "", "", 0), properties.peertube());
            assertEquals(new VideoIntegrationProperties.Playback(15000, 1), properties.playback());
            assertEquals(-1L, properties.upload().maxBytes());
        }
    }

    @Test
    void honorsLegacyPropertyNames() {
        try (var running =
                context(
                        "--DAILYMOTION_CLIENT_ID=client",
                        "--DAILYMOTION_CLIENT_SECRET=secret",
                        "--DAILYMOTION_PLAYER_ID=player",
                        "--DAILYMOTION_PROFILE_ID=profile",
                        "--PEERTUBE_INSTANCE_URL=https://video.example",
                        "--PEERTUBE_ALLOWED_ORIGINS=https://other.example,https://third.example",
                        "--PEERTUBE_UPLOAD_TOKEN=token",
                        "--PEERTUBE_UPLOAD_CHANNEL=10",
                        "--PLAYBACK_READINESS_TIMEOUT_MS=14000",
                        "--PLAYBACK_MAX_RETRIES=2",
                        "--VIDEO_UPLOAD_MAX_BYTES=4000000")) {
            var properties = running.getBean(VideoIntegrationProperties.class);
            assertEquals(
                    new VideoIntegrationProperties.Dailymotion(
                            "client", "secret", "player", "profile"),
                    properties.dailymotion());
            assertEquals(
                    new VideoIntegrationProperties.PeerTube(
                            "https://video.example",
                            "https://other.example,https://third.example",
                            "token",
                            10),
                    properties.peertube());
            assertEquals(new VideoIntegrationProperties.Playback(14000, 2), properties.playback());
            assertEquals(4000000L, properties.upload().maxBytes());
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(VideoIntegrationProperties.class)
    static class VideoConfig {}
}
