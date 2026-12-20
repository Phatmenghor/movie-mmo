package com.movie.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

@Configuration
@EnableJpaAuditing
@EnableConfigurationProperties({
    VideoIntegrationProperties.class,
    MediaIntegrationProperties.class,
    PublicCacheProperties.class,
    SessionProperties.class
})
public class ApplicationConfig {
    @Bean
    AuditorAware<String> auditorProvider() {
        return () ->
                Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                        .filter(
                                authentication ->
                                        authentication.isAuthenticated()
                                                && !"anonymousUser"
                                                        .equals(authentication.getName()))
                        .map(authentication -> authentication.getName());
    }
}
