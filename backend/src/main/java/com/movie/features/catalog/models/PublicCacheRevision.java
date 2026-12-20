package com.movie.features.catalog.models;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;

@Entity
@Table(name = "public_cache_revision")
@Getter
public class PublicCacheRevision {
    @Id
    private Boolean singleton;
    private UUID revision;
}
