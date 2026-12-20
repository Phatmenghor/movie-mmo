package com.resourcestorage.features.projectkey.model;

import com.resourcestorage.global.domain.BaseUuidEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media_projects")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaProject extends BaseUuidEntity {
    @Column(nullable = false, unique = true, updatable = false)
    private String code;

    private byte[] keyHash;
    private UUID keyId;
    private Instant keyChangedAt;
    private Instant deletionRequestedAt;

    public MediaProject(String code) {
        super(UUID.randomUUID(), Instant.now());
        this.code = code;
    }

    public void issueKey(UUID id, byte[] hash) {
        this.keyId = id;
        this.keyHash = hash;
        this.keyChangedAt = Instant.now();
    }

    public void revokeKey() {
        this.keyId = null;
        this.keyHash = null;
        this.keyChangedAt = Instant.now();
    }

    public void retire() {
        if (this.deletionRequestedAt == null) this.deletionRequestedAt = Instant.now();
        revokeKey();
    }
}
