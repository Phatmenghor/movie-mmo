package com.resourcestorage.features.projectkey.model;

import com.resourcestorage.shared.domain.BaseUUIDEntity;
import com.resourcestorage.shared.domain.StringTrimEntityListener.PreserveWhitespace;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "media_projects")
public class ProjectKeyEntity extends BaseUUIDEntity {
    @Column(nullable = false, unique = true, updatable = false)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @PreserveWhitespace
    @Column(unique = true, length = 255)
    private String projectKey;

    @Column(nullable = false, length = 32)
    private String status = "ACTIVE";
}
