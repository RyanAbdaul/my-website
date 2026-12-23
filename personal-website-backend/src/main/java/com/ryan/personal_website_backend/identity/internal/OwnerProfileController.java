package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.FileStorage;
import com.ryan.personal_website_backend.shared.NotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The site owner's public "about me" profile, stored on the admin's user row. */
@RestController
@RequiredArgsConstructor
class OwnerProfileController {

    private final UserRepo userRepo;
    private final FileStorage fileStorage;

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    OwnerProfileResponse publicProfile() {
        return response(userRepo.findFirstByAuthorities_AuthorityAndDisplayNameIsNotNull(Role.ADMIN.authority())
                .orElseThrow(() -> new NotFoundException("The profile has not been set up yet.")));
    }

    @GetMapping("/admin/profile")
    @Transactional(readOnly = true)
    OwnerProfileResponse profile(Authentication authentication) {
        return response(admin(authentication));
    }

    @PutMapping("/admin/profile")
    @Transactional
    OwnerProfileResponse update(Authentication authentication, @Valid @RequestBody UpdateOwnerProfileRequest request) {
        User user = admin(authentication);
        user.setDisplayName(request.name().trim());
        user.setHeadline(blankToNull(request.headline()));
        user.setBiography(blankToNull(request.biography()));
        user.setPhotoUrl(blankToNull(request.photoUrl()));
        user.setLinkedinUrl(blankToNull(request.linkedinUrl()));
        user.setGithubUrl(blankToNull(request.githubUrl()));
        return response(user);
    }

    @PostMapping(path = "/admin/profile/photo", consumes = "multipart/form-data")
    @Transactional
    OwnerProfileResponse uploadPhoto(Authentication authentication, @RequestParam("photo") MultipartFile photo) {
        User user = admin(authentication);
        user.setPhotoUrl(fileStorage.storeImage(photo, "admin-profile", FileStorage.Visibility.PUBLIC));
        return response(user);
    }

    /** Replaces the public CV; the previous file is deleted so an outdated CV can't be opened anymore. */
    @PostMapping(path = "/admin/profile/cv", consumes = "multipart/form-data")
    @Transactional
    OwnerProfileResponse uploadCv(Authentication authentication, @RequestParam("cv") MultipartFile cv) {
        User user = admin(authentication);
        String previous = user.getCvUrl();
        user.setCvUrl(fileStorage.storePublicPdf(cv, "cv"));
        fileStorage.deletePublic(previous);
        return response(user);
    }

    @DeleteMapping("/admin/profile/cv")
    @Transactional
    OwnerProfileResponse deleteCv(Authentication authentication) {
        User user = admin(authentication);
        String previous = user.getCvUrl();
        user.setCvUrl(null);
        fileStorage.deletePublic(previous);
        return response(user);
    }

    private User admin(Authentication authentication) {
        return userRepo.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new NotFoundException("Administrator not found."));
    }

    private static OwnerProfileResponse response(User user) {
        return new OwnerProfileResponse(user.getId(), user.getDisplayName(), user.getHeadline(),
                user.getBiography(), user.getPhotoUrl(),
                user.getCvUrl(), user.getLinkedinUrl(), user.getGithubUrl());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
