package com.resourcestorage.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.shared.constant.StorageHeaders;
import com.resourcestorage.shared.error.ApiErrors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.ServletWebRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Configuration
@EnableMethodSecurity
class StorageSecurity {
    @Bean
    SecurityFilterChain storageRoutes(
            HttpSecurity http,
            ObjectMapper mapper,
            ApiErrors apiErrors,
            @Value("${STORAGE_ADMIN_KEY}") String adminKey)
            throws Exception {
        byte[] secret = adminKey.getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32)
            throw new IllegalArgumentException("STORAGE_ADMIN_KEY must contain at least 32 bytes");
        return http.csrf(config -> config.disable())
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
                                routes.requestMatchers(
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
