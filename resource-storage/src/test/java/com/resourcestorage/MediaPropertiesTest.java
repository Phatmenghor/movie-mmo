package com.resourcestorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.shared.enums.StorageMode;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

class MediaPropertiesTest {
    private static final String TEST_KEY = "bootstrap-project-key-for-configuration-test";

    @Test
    void bindsBootstrapKeyAndDatabaseModeThroughExistingDeploymentSettings() {
        try (var context =
                context(
                        "--spring.profiles.active=local",
                        "--STORAGE_BOOTSTRAP_PROJECT_KEY=" + TEST_KEY,
                        "--MEDIA_STORAGE_MODE=DATABASE")) {
            var properties = context.getBean(MediaProperties.class);
            assertEquals(TEST_KEY, properties.getBootstrapProjectKey());
            assertEquals(StorageMode.DATABASE, properties.getStorage());
            assertFalse(properties.toString().contains(TEST_KEY));
        }
    }

    @Test
    void honorsExistingSpringPropertyAndFileMode() {
        try (var context =
                context(
                        "--spring.profiles.active=dev",
                        "--app.storage.bootstrap-project-key=" + TEST_KEY,
                        "--MEDIA_STORAGE_MODE=FILE")) {
            var properties = context.getBean(MediaProperties.class);
            assertEquals(TEST_KEY, properties.getBootstrapProjectKey());
            assertEquals(StorageMode.FILE, properties.getStorage());
            assertEquals(StorageMode.FILESYSTEM, properties.getStorageMode());
        }
    }

    private ConfigurableApplicationContext context(String... properties) {
        return new SpringApplicationBuilder(MediaConfig.class)
                .web(WebApplicationType.NONE)
                .logStartupInfo(false)
                .run(properties);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(MediaProperties.class)
    static class MediaConfig {}
}
