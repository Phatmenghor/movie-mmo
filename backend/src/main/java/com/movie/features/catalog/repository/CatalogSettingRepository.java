package com.movie.features.catalog.repository;

import com.movie.features.catalog.models.CatalogSetting;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CatalogSettingRepository extends JpaRepository<CatalogSetting, String> {}
