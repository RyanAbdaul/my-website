package com.ryan.personal_website_backend.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * Stores uploaded images on disk.
 * <ul>
 *   <li>{@link Visibility#PUBLIC} files live under {@code app.upload-dir} and are served at {@code /api/uploads/**}.</li>
 *   <li>{@link Visibility#PRIVATE} files (e.g. payment receipts) live under {@code app.private-upload-dir}
 *       and are only reachable through an authorized controller via {@link #loadPrivate(String)}.</li>
 * </ul>
 */
@Component
public class FileStorage {

    public enum Visibility { PUBLIC, PRIVATE }

    private static final long MAX_IMAGE_BYTES = 5 * 1024 * 1024;
    private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
            MediaType.IMAGE_JPEG_VALUE, "jpg",
            MediaType.IMAGE_PNG_VALUE, "png",
            "image/webp", "webp"
    );

    private final Path publicRoot;
    private final Path privateRoot;

    public FileStorage(@Value("${app.upload-dir}") String publicDir,
                       @Value("${app.private-upload-dir}") String privateDir) {
        this.publicRoot = Path.of(publicDir).toAbsolutePath().normalize();
        this.privateRoot = Path.of(privateDir).toAbsolutePath().normalize();
    }

    /**
     * Validates and stores an image.
     *
     * @return for PUBLIC files the URL path the browser can load; for PRIVATE files the storage key
     */
    public String storeImage(MultipartFile file, String folder, Visibility visibility) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please choose an image file.");
        if (file.getSize() > MAX_IMAGE_BYTES) throw new BadRequestException("Image files must be 5 MB or smaller.");
        String extension = IMAGE_EXTENSIONS.get(file.getContentType());
        if (extension == null) throw new BadRequestException("Use a JPG, PNG, or WebP image.");

        String key = folder + "/" + UUID.randomUUID() + "." + extension;
        Path root = visibility == Visibility.PUBLIC ? publicRoot : privateRoot;
        Path target = resolveInside(root, key);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save the uploaded file.", exception);
        }
        return visibility == Visibility.PUBLIC ? "/api/uploads/" + key : key;
    }

    public Resource loadPrivate(String key) {
        Path path = resolveInside(privateRoot, key);
        if (!Files.isRegularFile(path)) throw new NotFoundException("File not found.");
        return new PathResource(path);
    }

    public void deletePrivate(String key) {
        try {
            Files.deleteIfExists(resolveInside(privateRoot, key));
        } catch (IOException ignored) {
            // Best effort: an orphaned file is harmless.
        }
    }

    private static Path resolveInside(Path root, String key) {
        Path resolved = root.resolve(key).normalize();
        if (!resolved.startsWith(root)) throw new BadRequestException("Invalid file path.");
        return resolved;
    }
}
