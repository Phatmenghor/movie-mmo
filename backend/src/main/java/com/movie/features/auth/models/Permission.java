package com.movie.features.auth.models;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "permissions")
@Getter
public class Permission {
    @Id
    private String code;
}
