package com.resourcestorage.features.storage.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "media_cleanup")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaCleanup {
    @Id
    private String path;
}
