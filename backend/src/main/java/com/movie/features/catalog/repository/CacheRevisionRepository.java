package com.movie.features.catalog.repository;

import com.movie.features.catalog.models.PublicCacheRevision;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.UUID;

public interface CacheRevisionRepository extends Repository<PublicCacheRevision, Boolean> {
    @Query("select r.revision from PublicCacheRevision r where r.singleton = true")
    UUID revision();
}
