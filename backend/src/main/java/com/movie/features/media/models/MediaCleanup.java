package com.movie.features.media.models;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "media_cleanup")
@Getter
public class MediaCleanup {
    @Id
    private String path;
}
