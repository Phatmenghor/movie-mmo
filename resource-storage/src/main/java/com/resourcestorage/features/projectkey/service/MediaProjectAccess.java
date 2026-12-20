package com.resourcestorage.features.projectkey.service;

import com.resourcestorage.features.projectkey.dto.filter.ProjectFilterRequest;
import com.resourcestorage.features.projectkey.dto.response.Project;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;

import java.util.List;

public interface MediaProjectAccess {
    String authorize(String supplied);

    boolean isActive(String code);

    void lockActive(String code);

    List<Project> projects(ProjectFilterRequest filter);

    ProjectKey create(String project);

    ProjectKey rotate(String project);

    Project revoke(String project);

    void protectBootstrapProject(String project);
}
