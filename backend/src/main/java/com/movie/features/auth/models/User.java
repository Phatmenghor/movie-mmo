package com.movie.features.auth.models;

import com.movie.shared.domain.BaseUUIDEntity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;

import java.time.Instant;

@Getter
@Entity
@Table(name = "users")
@AttributeOverride(
        name = "id",
        column = @Column(name = "public_id", updatable = false, nullable = false))
public class User extends BaseUUIDEntity {
    @Column(name = "id", insertable = false, updatable = false)
    private long legacyId;

    private String email;
    private String displayName;
    private String role;
    private boolean enabled;
    private Instant lastLoginAt;
}
