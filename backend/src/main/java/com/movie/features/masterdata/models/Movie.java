package com.movie.features.masterdata.models;

import com.movie.shared.domain.BaseUUIDEntity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.Generated;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "movies")
@AttributeOverride(
        name = "id",
        column = @Column(name = "public_id", nullable = false, updatable = false))
public class Movie extends BaseUUIDEntity {
    @Generated
    @Column(name = "id", nullable = false, insertable = false, updatable = false)
    private Long catalogId;

    private String title;
    private BigDecimal rating;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", referencedColumnName = "id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movie_type_id", referencedColumnName = "id")
    private MovieType movieType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", referencedColumnName = "id")
    private MovieGroup group;
}
