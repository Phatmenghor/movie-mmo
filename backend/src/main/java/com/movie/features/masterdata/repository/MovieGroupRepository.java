package com.movie.features.masterdata.repository;

import com.movie.features.masterdata.models.MovieGroup;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface MovieGroupRepository
        extends JpaRepository<MovieGroup, UUID>, JpaSpecificationExecutor<MovieGroup> {
    Optional<MovieGroup> findByCatalogIdAndIsDeletedFalse(long catalogId);
}
