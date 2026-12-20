package com.movie.features.catalog.models;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "genres")
public class Genre extends CatalogRecord {
    private String name;
    private String nameKm;
    private String image;
}
