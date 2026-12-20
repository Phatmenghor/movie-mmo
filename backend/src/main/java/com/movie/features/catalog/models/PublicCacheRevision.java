package com.movie.features.catalog.models;

import jakarta.persistence.*;

import lombok.Getter;

import java.util.UUID;

@Entity
@Table(name = "public_cache_revision")
@Getter
public class PublicCacheRevision {
    @Id private Boolean singleton;
    private UUID revision;
}
