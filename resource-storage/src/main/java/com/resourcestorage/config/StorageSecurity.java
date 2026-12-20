package com.resourcestorage.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.shared.error.ApiErrors;
import org.springframework.http.HttpStatus;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
class StorageSecurity {
    @Bean
    SecurityFilterChain storageRoutes(HttpSecurity http, ObjectMapper mapper, ApiErrors apiErrors, @Value("${STORAGE_ADMIN_KEY}") String adminKey) throws Exception {
        byte[] secret = adminKey.getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) throw new IllegalArgumentException("STORAGE_ADMIN_KEY must contain at least 32 bytes");
        return http.csrf(config -> config.disable())
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) -> apiErrors.write(mapper, response, HttpStatus.FORBIDDEN, new ServletWebRequest(request)))
                        .accessDeniedHandler((request, response, error) -> apiErrors.write(mapper, response, HttpStatus.FORBIDDEN, new ServletWebRequest(request))))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/projects.js", "/projects.css").permitAll()
                        .requestMatchers("/actuator/health", "/error", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/v1/admin/media/projects", "/api/v1/admin/media/projects/**").access((actor, context) -> {
                            String supplied = context.getRequest().getHeader("X-Storage-Admin-Key");
                            return new AuthorizationDecision(supplied != null &&
                                    MessageDigest.isEqual(secret, supplied.getBytes(StandardCharsets.UTF_8)));
                        })
                        .requestMatchers("/api/v1/media/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/media/**").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/media/**").permitAll()
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    OpenAPI storageApi() {
        return new OpenAPI().info(new Info().title("Resource Storage API").version("1.0.0"))
                .components(new Components()
                        .addSecuritySchemes("projectKey", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER).name("X-Project-Key"))
                        .addSecuritySchemes("storageAdminKey", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER).name("X-Storage-Admin-Key")));
    }
}
