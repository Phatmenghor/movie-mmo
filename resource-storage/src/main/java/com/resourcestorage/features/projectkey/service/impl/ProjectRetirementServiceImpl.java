package com.resourcestorage.features.projectkey.service.impl;

import com.resourcestorage.features.projectkey.dto.response.Project;
import com.resourcestorage.features.projectkey.mapper.ProjectMapper;
import com.resourcestorage.features.projectkey.repository.MediaProjectRepository;
import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.projectkey.service.ProjectRetirementService;
import com.resourcestorage.features.storage.service.ProjectStorageCleanup;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProjectRetirementServiceImpl implements ProjectRetirementService {
    private final MediaProjectAccess access;
    private final MediaProjectRepository projects;
    private final ProjectStorageCleanup storage;
    private final ProjectMapper mapper;

    @Transactional
    public Project retire(String code) {
        access.protectBootstrapProject(code);
        storage.lockReferences();
        var project =
                projects.findForUpdate(code)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Media project not found"));
        if (storage.hasReferences(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project has images in use");
        }
        project.retire();
        storage.queueProject(code);
        return mapper.toResponse(project, false);
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void finishCleanup() {
        storage.lockReferences();
        for (var project : projects.findRetiredReadyForCleanup()) {
            try {
                storage.removeProjectTree(project.getCode());
                projects.delete(project);
            } catch (IOException error) {
                log.warn("Project directory cleanup will retry for {}", project.getCode(), error);
            }
        }
    }
}
