package com.resourcestorage.config;

import com.resourcestorage.shared.constant.StorageHeaders;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {
    @Bean
    OpenAPI storageApi() {
        return new OpenAPI()
                .info(new Info().title("Resource Storage API").version("1.0.0"))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        "projectKey",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                                .name(StorageHeaders.PROJECT_KEY))
                                .addSecuritySchemes(
                                        "storageAdminKey",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.APIKEY)
                                                .in(SecurityScheme.In.HEADER)
                                                .name(StorageHeaders.ADMIN_KEY)));
    }
}
