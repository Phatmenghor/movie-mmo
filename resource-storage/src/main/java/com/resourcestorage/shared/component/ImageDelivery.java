package com.resourcestorage.shared.component;

import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.shared.constant.StorageHeaders;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class ImageDelivery {
    private static final CacheControl IMAGE_CACHE =
            CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();
    private final MediaService media;

    public ResponseEntity<Resource> deliver(ImageReadRequest imageRequest, WebRequest request) {
        var image = media.read(imageRequest);
        String etag =
                "W/\"" + image.getAssetId() + "-" + imageRequest.getSize().queryValue() + "\"";
        if (request.checkNotModified(etag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).build();
        }
        return ResponseEntity.ok()
                .contentLength(image.getLength())
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .eTag(etag)
                .cacheControl(IMAGE_CACHE)
                .header(StorageHeaders.CONTENT_TYPE_OPTIONS, "nosniff")
                .body(image.getResource());
    }
}
