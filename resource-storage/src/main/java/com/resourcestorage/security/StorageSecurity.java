package com.resourcestorage.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.exception.ApiErrors;
import com.resourcestorage.global.constant.StorageHeaders;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Configuration
@EnableMethodSecurity
class StorageSecurity {
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("*"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    SecurityFilterChain storageRoutes(
            HttpSecurity http,
            ObjectMapper mapper,
            ApiErrors apiErrors,
            @Value("${app.storage.admin-key}") String adminKey)
            throws Exception {
        byte[] secret = adminKey.getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32)
            throw new IllegalArgumentException("STORAGE_ADMIN_KEY must contain at least 32 bytes");
        return http.csrf(config -> config.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(
                        config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(
                        errors ->
                                errors.authenticationEntryPoint(
                                                (request, response, error) ->
                                                        apiErrors.write(
                                                                mapper,
                                                                response,
                                                                HttpStatus.FORBIDDEN,
                                                                new ServletWebRequest(request)))
                                        .accessDeniedHandler(
                                                (request, response, error) ->
                                                        apiErrors.write(
                                                                mapper,
                                                                response,
                                                                HttpStatus.FORBIDDEN,
                                                                new ServletWebRequest(request))))
                .authorizeHttpRequests(
                        routes ->
                                routes.dispatcherTypeMatchers(DispatcherType.ERROR)
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/",
                                                "/index.html",
                                                "/projects.js",
                                                "/projects.css")
                                        .permitAll()
                                        .requestMatchers(
                                                "/actuator/health",
                                                "/error",
                                                "/swagger-ui/**",
                                                "/swagger-ui.html",
                                                "/v3/api-docs/**")
                                        .permitAll()
                                        .requestMatchers(
                                                "/api/v1/admin/media/projects",
                                                "/api/v1/admin/media/projects/**")
                                        .access(
                                                (actor, context) -> {
                                                    String supplied =
                                                            context.getRequest()
                                                                    .getHeader(
                                                                            StorageHeaders
                                                                                    .ADMIN_KEY);
                                                    return new AuthorizationDecision(
                                                            supplied != null
                                                                    && MessageDigest.isEqual(
                                                                            secret,
                                                                            supplied.getBytes(
                                                                                    StandardCharsets
                                                                                            .UTF_8)));
                                                })
                                        .requestMatchers("/api/v1/media/**")
                                        .permitAll()
                                        .requestMatchers(HttpMethod.GET, "/media/**")
                                        .permitAll()
                                        .requestMatchers(HttpMethod.HEAD, "/media/**")
                                        .permitAll()
                                        .anyRequest()
                                        .denyAll())
                .build();
    }
}
