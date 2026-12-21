package com.resourcestorage.features.storage.service.impl;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.features.storage.dto.response.EncodedImage;
import com.resourcestorage.features.storage.dto.response.EncodedImageVariants;
import com.resourcestorage.shared.enums.VariantMode;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Semaphore;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.MemoryCacheImageOutputStream;

@Component
@RequiredArgsConstructor
public class ImageProcessor {
    private static final int SMALL_EDGE = 320;
    private static final int LARGE_EDGE = 1600;
    private static final Set<String> FORMATS = Set.of("jpeg", "jpg", "png", "webp");
    private final Semaphore slots = new Semaphore(2);
    private final MediaProperties config;

    public EncodedImage encode(MultipartFile file, VariantMode mode) {
        return encode(file, mode, false).getPrimary();
    }

    public EncodedImageVariants encodeBatch(MultipartFile file) {
        return encode(file, VariantMode.BOTH, true);
    }

    private EncodedImageVariants encode(MultipartFile file, VariantMode mode, boolean batch) {
        if (file.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image is empty");
        if (file.getSize() > config.getMaxUploadMb() * 1024L * 1024L) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE, "Image exceeds the upload limit");
        }
        if (!slots.tryAcquire())
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Try uploading again shortly");
        try (var raw = file.getInputStream();
                var stream = ImageIO.createImageInputStream(raw)) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw unsupported();
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!FORMATS.contains(format)) throw unsupported();
                reader.setInput(stream, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > config.getMaxPixels()) {
                    throw new ResponseStatusException(
                            HttpStatus.PAYLOAD_TOO_LARGE,
                            "Image dimensions exceed the upload limit");
                }
                int target = mode == VariantMode.SMALL ? SMALL_EDGE : LARGE_EDGE;
                var parameters = reader.getDefaultReadParam();
                int sample = Math.max(1, Math.max(width, height) / target);
                parameters.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage image = reader.read(0, parameters);
                try {
                    int orientation = orientation(file);
                    float quality = mode == VariantMode.SMALL ? .72f : .83f;
                    var compressed = jpeg(image, orientation, target, quality);
                    if (!batch) return new EncodedImageVariants(compressed, null, null);
                    var small = jpeg(image, orientation, SMALL_EDGE, .72f);
                    String contentType = format.equals("jpg") ? "image/jpeg" : "image/" + format;
                    return new EncodedImageVariants(
                            compressed, small, new EncodedImage(file.getBytes(), width, height, contentType));
                } finally {
                    image.flush();
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException error) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "Image could not be decoded", error);
        } finally {
            slots.release();
        }
    }

    private static int orientation(MultipartFile file) {
        try (var bytes = file.getInputStream()) {
            var directory =
                    ImageMetadataReader.readMetadata(bytes)
                            .getFirstDirectoryOfType(ExifIFD0Directory.class);
            Integer value =
                    directory == null
                            ? null
                            : directory.getInteger(ExifIFD0Directory.TAG_ORIENTATION);
            return value == null ? 1 : value;
        } catch (IOException | com.drew.imaging.ImageProcessingException error) {
            return 1;
        }
    }

    private static EncodedImage jpeg(BufferedImage source, int orientation, int edge, float quality)
            throws IOException {
        int w = source.getWidth();
        int h = source.getHeight();
        double scale = Math.min(1, (double) edge / Math.max(w, h));
        boolean swaps = orientation >= 5 && orientation <= 8;
        int width = Math.max(1, (int) Math.round(scale * (swaps ? h : w)));
        int height = Math.max(1, (int) Math.round(scale * (swaps ? w : h)));
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.scale((double) width / (swaps ? h : w), (double) height / (swaps ? w : h));
            var transform =
                    switch (orientation) {
                        case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0);
                        case 3 -> new AffineTransform(-1, 0, 0, -1, w, h);
                        case 4 -> new AffineTransform(1, 0, 0, -1, 0, h);
                        case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
                        case 6 -> new AffineTransform(0, 1, -1, 0, h, 0);
                        case 7 -> new AffineTransform(0, -1, -1, 0, h, w);
                        case 8 -> new AffineTransform(0, -1, 1, 0, 0, w);
                        default -> new AffineTransform();
                    };
            graphics.drawImage(source, transform, null);
        } finally {
            graphics.dispose();
        }
        var buffer = new ByteArrayOutputStream();
        var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (var output = new MemoryCacheImageOutputStream(buffer)) {
            writer.setOutput(output);
            var parameters = writer.getDefaultWriteParam();
            parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parameters.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), parameters);
        } finally {
            writer.dispose();
            image.flush();
        }
        return new EncodedImage(buffer.toByteArray(), width, height, "image/jpeg");
    }

    private static ResponseStatusException unsupported() {
        return new ResponseStatusException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Supported image formats are JPEG, PNG and WebP");
    }
}
