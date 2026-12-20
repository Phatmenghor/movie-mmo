package com.movie.features.catalog.models;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "movies")
public class Movie extends CatalogRecord {
    private String title;
    private String synopsis;
    private int releaseYear;
    private java.math.BigDecimal rating;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "genre_id")
    private Genre genre;

    private boolean featured;
    private boolean trending;
    private boolean published;
    private String poster;
    private String backdrop;
    private String thumbnail;
    private boolean needsVideoMigration;
    private String titleKm;
    private String synopsisKm;
    private String summaryEn;
    private String summaryKm;

    @org.hibernate.annotations.Formula(
            """
            (select count(*) from movie_video_sources s join video_providers p on p.id=s.provider_id
             where s.movie_id=id and s.enabled and p.enabled and s.status<>'BROKEN')
            """)
    private long sourceCount;
}
