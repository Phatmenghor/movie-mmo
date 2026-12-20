package com.movie.features.catalog.repository;

import com.movie.features.catalog.models.Movie;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MovieRepository
        extends JpaRepository<Movie, Long>, JpaSpecificationExecutor<Movie> {
    @Override
    @EntityGraph(attributePaths = "genre")
    org.springframework.data.domain.Page<Movie> findAll(
            org.springframework.data.jpa.domain.Specification<Movie> specification,
            org.springframework.data.domain.Pageable page);

    @Override
    @EntityGraph(attributePaths = "genre")
    java.util.Optional<Movie> findById(Long id);
}
