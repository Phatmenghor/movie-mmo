package com.movie.features.auth.models;

import com.movie.shared.domain.BaseUUIDEntity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "users")
@AttributeOverride(
        name = "id",
        column = @Column(name = "public_id", updatable = false, nullable = false))
public class User extends BaseUUIDEntity {
    private String email;
    private String displayName;
    private String role;
    private boolean enabled;
    private Instant lastLoginAt;
}
