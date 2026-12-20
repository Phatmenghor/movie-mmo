package com.movie.features.masterdata.models;

import com.movie.shared.domain.BaseUUIDEntity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.Generated;

@Getter
@Setter
@Entity
@Table(name = "categories")
@AttributeOverride(
        name = "id",
        column = @Column(name = "public_id", nullable = false, updatable = false))
public class Category extends BaseUUIDEntity {
    @Generated
    @Column(name = "id", nullable = false, insertable = false, updatable = false)
    private Long catalogId;

    private String name;
    private String nameKm;
    private String description;
    private int sortOrder;
    private String status = "ACTIVE";
    private String imageUrl;
}
