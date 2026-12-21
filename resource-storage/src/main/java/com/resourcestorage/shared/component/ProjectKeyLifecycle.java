package com.resourcestorage.shared.component;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.features.projectkey.repository.ProjectKeyRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class ProjectKeyLifecycle implements ApplicationRunner {

    private final ProjectKeyRepository projects;
    private final ProjectKeyGenerator keyGenerator;
    private final MediaProperties config;

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        String key = config.getBootstrapProjectKey();

        if (!StringUtils.hasLength(key)) {
            return;
        }

        if (!keyGenerator.isValidLength(key)) {
            throw new IllegalArgumentException(
                    "The bootstrap project key must contain 32–256 UTF-16 units and fit in"
                        + " VARCHAR(255)");
        }

        projects.bootstrap(config.getProject(), key);
    }
}
