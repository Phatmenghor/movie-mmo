package com.resourcestorage.features.projectkey.service.impl;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.features.projectkey.dto.filter.ProjectFilterRequest;
import com.resourcestorage.features.projectkey.dto.response.Project;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;
import com.resourcestorage.features.projectkey.mapper.ProjectMapper;
import com.resourcestorage.features.projectkey.model.MediaProject;
import com.resourcestorage.features.projectkey.repository.MediaProjectRepository;
import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.projectkey.specification.MediaProjectSpecification;
import com.resourcestorage.global.constant.MediaNames;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class MediaProjectAccessImpl implements MediaProjectAccess, ApplicationRunner {
    private final MediaProjectRepository projects;
    private final ProjectMapper mapper;
    private final String bootstrapProject;
    private final byte[] bootstrapKeyHash;
    private final SecureRandom random = new SecureRandom();

    public MediaProjectAccessImpl(
            MediaProjectRepository projects,
            ProjectMapper mapper,
            MediaProperties config,
            @Value("${app.storage.bootstrap-project-key:}") String key) {
        this.projects = projects;
        this.mapper = mapper;
        this.bootstrapProject = config.getProject();
        if (!key.isEmpty()
                && (key.getBytes(StandardCharsets.UTF_8).length < 32 || key.length() > 256))
            throw new IllegalArgumentException(
                    "The bootstrap project key must contain 32–256 characters");
        this.bootstrapKeyHash = key.isEmpty() ? null : hash(key);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (bootstrapKeyHash != null) projects.bootstrap(bootstrapProject, bootstrapKeyHash);
    }

    public String authorize(String supplied) {
        if (supplied == null || supplied.length() < 32 || supplied.length() > 256) throw denied();
        return projects.resolveActiveKey(hash(supplied))
                .orElseThrow(MediaProjectAccessImpl::denied);
    }

    public boolean isActive(String code) {
        return projects.existsByCodeAndDeletionRequestedAtIsNull(code);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void lockActive(String code) {
        projects.findByCodeAndDeletionRequestedAtIsNull(code)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Media project not found"));
    }

    public List<Project> projects(ProjectFilterRequest filter) {
        return projects.findAll(MediaProjectSpecification.filter(filter), Sort.by("code")).stream()
                .map(project -> mapper.toResponse(project, deploymentManaged(project.getCode())))
                .toList();
    }

    @Transactional
    public ProjectKey create(String project) {
        if (MediaNames.reservedProjectCode(project))
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Project code is reserved for legacy storage");
        if (projects.existsByCode(project)) throw duplicateProject();
        var record = new MediaProject(project);
        var key = issueKey(record);
        try {
            projects.saveAndFlush(record);
        } catch (DataIntegrityViolationException error) {
            throw duplicateProject();
        }
        return key;
    }

    @Transactional
    public ProjectKey rotate(String project) {
        protectBootstrapProject(project);
        return issueKey(activeForUpdate(project));
    }

    @Transactional
    public Project revoke(String project) {
        protectBootstrapProject(project);
        var record = activeForUpdate(project);
        record.revokeKey();
        return mapper.toResponse(record, false);
    }

    private MediaProject activeForUpdate(String project) {
        return projects.findForUpdate(project)
                .filter(record -> record.getDeletionRequestedAt() == null)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Media project not found"));
    }

    public void protectBootstrapProject(String project) {
        if (deploymentManaged(project))
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Manage this project key through deployment configuration");
    }

    private boolean deploymentManaged(String project) {
        return bootstrapKeyHash != null && bootstrapProject.equals(project);
    }

    private ProjectKey issueKey(MediaProject project) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String key = "sm_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        UUID id = UUID.randomUUID();
        project.issueKey(id, hash(key));
        return new ProjectKey(
                project.getCode(), project.getId(), id, key, mapper.toResponse(project, false));
    }

    private static byte[] hash(String key) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(key.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static ResponseStatusException denied() {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Invalid project key or project access denied");
    }

    private static ResponseStatusException duplicateProject() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Project code is already in use");
    }
}
