package com.ryan.personal_website_backend.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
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
        return visibility == Visibility.PUBLIC ? PUBLIC_URL + key : key;
    }

    private static final String PUBLIC_URL = "/api/uploads/";
    private static final long MAX_PDF_BYTES = 10 * 1024 * 1024;
    private static final byte[] PDF_SIGNATURE = {'%', 'P', 'D', 'F', '-'};

    /** Stores a PDF anyone may open and returns its URL. The content is checked, not just the file name. */
    public String storePublicPdf(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please choose a PDF file.");
        if (file.getSize() > MAX_PDF_BYTES) throw new BadRequestException("The PDF must be 10 MB or smaller.");
        String key = folder + "/" + UUID.randomUUID() + ".pdf";
        Path target = resolveInside(publicRoot, key);
        try {
            try (InputStream content = file.getInputStream()) {
                if (!Arrays.equals(content.readNBytes(PDF_SIGNATURE.length), PDF_SIGNATURE)) {
                    throw new BadRequestException("This file isn't a PDF.");
                }
            }
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save the uploaded file.", exception);
        }
        return PUBLIC_URL + key;
    }

    /** Deletes a file previously stored as public, given its URL. Other URLs and null are ignored. */
    public void deletePublic(String url) {
        if (url == null || !url.startsWith(PUBLIC_URL)) return;
        try {
            Files.deleteIfExists(resolveInside(publicRoot, url.substring(PUBLIC_URL.length())));
        } catch (IOException ignored) {
            // Best effort, as for private files.
        }
    }

    private static final long MAX_DOCUMENT_BYTES = 20 * 1024 * 1024;
    private static final java.util.Set<String> DOCUMENT_EXTENSIONS = java.util.Set.of(
            "pdf", "zip", "txt", "md", "csv", "json", "sql", "java", "py", "js", "ts", "html", "css", "xml",
            "yaml", "yml", "png", "jpg", "jpeg", "webp", "gif", "docx", "xlsx", "pptx");

    /** A stored private document: storage key plus what to call it when downloaded. */
    public record StoredDocument(String key, String fileName, long size) {
    }

    /** Stores a document (slides, PDFs, code, archives) privately; served only through access-checked endpoints. */
    public StoredDocument storeDocument(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please choose a file.");
        if (file.getSize() > MAX_DOCUMENT_BYTES) throw new BadRequestException("Files must be 20 MB or smaller.");
        String original = file.getOriginalFilename() == null ? "file" : Path.of(file.getOriginalFilename()).getFileName().toString();
        int dot = original.lastIndexOf('.');
        String extension = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
        if (!DOCUMENT_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("This file type isn't allowed. Use PDF, ZIP, images, text or code files.");
        }
        String key = folder + "/" + UUID.randomUUID() + "." + extension;
        Path target = resolveInside(privateRoot, key);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to save the uploaded file.", exception);
        }
        String safeName = original.replaceAll("[^\\w.\\- ]", "_");
        return new StoredDocument(key, safeName.length() > 200 ? safeName.substring(0, 200) : safeName, file.getSize());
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
