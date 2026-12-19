package com.movie.features.catalog.dto;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record Genre(String name, String name_km, String image) {}
    public record Movie(String title, String synopsis, Integer release_year, BigDecimal rating, Long genre_id,
                 boolean featured, boolean trending, boolean published, String poster, String backdrop,
                 String thumbnail, String title_km, String synopsis_km, String summary_en, String summary_km) {}
    public record Ad(String title, String slot_id, String placement, String banner, String script_url,
              String target_url, boolean enabled, String title_km) {}
}
