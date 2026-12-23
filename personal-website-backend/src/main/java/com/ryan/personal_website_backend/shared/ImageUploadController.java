package com.ryan.personal_website_backend.shared;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;

/**
 * Admin image uploads (course thumbnails, portfolio images, home-page art, ...).
 * Files are stored on the server's upload volume and served publicly at the returned URL.
 */
@RestController
@RequiredArgsConstructor
class ImageUploadController {

    private static final Set<String> FOLDERS = Set.of("courses", "projects", "certificates", "site", "payments", "general");

    private final FileStorage fileStorage;

    @PostMapping(path = "/admin/uploads/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam(defaultValue = "general") String folder) {
        if (!FOLDERS.contains(folder)) throw new BadRequestException("Unknown upload folder.");
        return Map.of("url", fileStorage.storeImage(file, folder, FileStorage.Visibility.PUBLIC));
    }
}
