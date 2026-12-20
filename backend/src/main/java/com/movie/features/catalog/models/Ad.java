package com.movie.features.catalog.models;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ads")
public class Ad extends CatalogRecord {
    private String title;
    private String titleKm;
    private String slotId;
    private String placement;
    private String banner;
    private String scriptUrl;
    private String targetUrl;
    private boolean enabled;

    @Column(updatable = false)
    private long impressions;

    @Column(updatable = false)
    private long clicks;
}
