package com.movie.features.masterdata.repository;

import com.movie.features.masterdata.models.Movie;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface MovieRepository
        extends JpaRepository<Movie, UUID>, JpaSpecificationExecutor<Movie> {
    @Override
    @EntityGraph(attributePaths = {"category", "movieType", "group"})
    Page<Movie> findAll(Specification<Movie> specification, Pageable page);

    @EntityGraph(attributePaths = {"category", "movieType", "group"})
    Optional<Movie> findByCatalogIdAndIsDeletedFalse(long catalogId);

    boolean existsByCatalogIdAndIsDeletedFalse(long catalogId);
}
