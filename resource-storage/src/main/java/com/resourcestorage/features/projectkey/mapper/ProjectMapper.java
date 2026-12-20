package com.resourcestorage.features.projectkey.mapper;

import com.resourcestorage.features.projectkey.dto.response.Project;
import com.resourcestorage.features.projectkey.model.MediaProject;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProjectMapper {
    @Mapping(target = "deploymentManaged", source = "deploymentManaged")
    Project toResponse(MediaProject project, boolean deploymentManaged);
}
