package com.resourcestorage;

import com.resourcestorage.config.MediaProperties;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@EnableConfigurationProperties(MediaProperties.class)
@SpringBootApplication
public class ResourceStorageApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResourceStorageApplication.class, args);
    }
}
