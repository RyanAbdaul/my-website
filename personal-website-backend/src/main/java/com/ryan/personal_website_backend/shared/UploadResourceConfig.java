package com.ryan.personal_website_backend.shared;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Serves the public uploads. Every upload gets a new random name, so browsers may keep a picture without asking again.
 * An old CV or payment QR code is deleted so that nobody opens it anymore, so those are never kept.
 */
@Configuration
public class UploadResourceConfig implements WebMvcConfigurer {
    private static final List<String> NEVER_KEPT = List.of("cv", "payments");
    private final String uploadLocation;

    public UploadResourceConfig(@Value("${app.upload-dir}") String uploadDir) {
        // A folder's address only ends in a slash when the folder exists already.
        String location = Path.of(uploadDir).toAbsolutePath().normalize().toUri().toString();
        this.uploadLocation = location.endsWith("/") ? location : location + "/";
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        for (String folder : NEVER_KEPT) {
            registry.addResourceHandler("/uploads/" + folder + "/**").addResourceLocations(uploadLocation + folder + "/")
                    .setCacheControl(CacheControl.noStore());
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(uploadLocation)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
