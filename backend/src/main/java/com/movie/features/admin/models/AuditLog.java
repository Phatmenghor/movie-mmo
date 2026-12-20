package com.movie.features.admin.models;

import com.movie.global.domain.BaseUUIDEntity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "audit_logs")
@AttributeOverride(
        name = "id",
        column = @Column(name = "public_id", nullable = false, updatable = false))
public class AuditLog extends BaseUUIDEntity {
    private Long actorId;
    private String action;
    private String entityType;
    private String entityId;
}
