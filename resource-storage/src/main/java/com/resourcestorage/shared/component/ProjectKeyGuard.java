package com.resourcestorage.shared.component;

import com.resourcestorage.exception.ApiException;
import com.resourcestorage.features.projectkey.repository.ProjectKeyRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ProjectKeyGuard {

    private final ProjectKeyRepository projects;
    private final ProjectKeyGenerator keyGenerator;

    public String authorize(String supplied) {
        String message = "Invalid project key or project access denied";

        if (!keyGenerator.isValidLength(supplied)) {
            throw ApiException.forbidden(message);
        }

        return projects.resolveActiveKey(supplied)
                .orElseThrow(() -> ApiException.forbidden(message));
    }

    public boolean isActive(String code) {
        return projects.existsByCodeAndIsDeletedFalseAndStatus(code, "ACTIVE");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockActive(String code) {
        projects.findByCodeAndIsDeletedFalseAndStatus(code, "ACTIVE")
                .orElseThrow(() -> ApiException.notFound("Media project not found"));
    }
}
