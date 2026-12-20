package com.movie.features.catalog.repository;

import com.movie.features.catalog.models.Genre;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface GenreRepository
        extends JpaRepository<Genre, Long>, JpaSpecificationExecutor<Genre> {
    java.util.List<Genre> findAllByOrderByNameAsc();
}
