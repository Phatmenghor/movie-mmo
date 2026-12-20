package com.resourcestorage.features.projectkey.mapper;

import com.resourcestorage.features.projectkey.dto.request.ProjectKeyRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyUpdateRequest;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;
import com.resourcestorage.features.projectkey.model.ProjectKeyEntity;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;
import java.util.Locale;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProjectKeyMapper {
    ProjectKey toResponse(ProjectKeyEntity project);

    List<ProjectKey> toResponses(List<ProjectKeyEntity> projects);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "isDeleted", ignore = true)
    @Mapping(target = "newEntity", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "code", source = "code")
    @Mapping(target = "projectKey", source = "projectKey")
    ProjectKeyEntity toEntity(ProjectKeyRequest request, String code, String projectKey);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "isDeleted", ignore = true)
    @Mapping(target = "newEntity", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "projectKey", ignore = true)
    @Mapping(target = "status", qualifiedByName = "normalizeStatus")
    void updateEntity(ProjectKeyUpdateRequest request, @MappingTarget ProjectKeyEntity entity);

    @Named("normalizeStatus")
    default String normalizeStatus(String status) {
        return status.toUpperCase(Locale.ROOT);
    }
}
