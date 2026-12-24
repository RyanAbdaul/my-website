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

import java.util.Optional;

/**
 * The site owner's public "about me" profile. There is one, on the user row of the first admin who has it filled in,
 * and every admin account edits that one: what is saved is always what visitors see.
 */
@RestController
@RequiredArgsConstructor
class OwnerProfileController {

    private final UserRepo userRepo;
    private final FileStorage fileStorage;

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    OwnerProfileResponse publicProfile() {
        return response(owner().orElseThrow(() -> new NotFoundException("The profile has not been set up yet.")));
    }

    @GetMapping("/admin/profile")
    @Transactional(readOnly = true)
    OwnerProfileResponse profile(Authentication authentication) {
        return response(profileOf(authentication));
    }

    @PutMapping("/admin/profile")
    @Transactional
    OwnerProfileResponse update(Authentication authentication, @Valid @RequestBody UpdateOwnerProfileRequest request) {
        User user = profileOf(authentication);
        user.setDisplayName(request.name().trim());
        user.setHeadline(blankToNull(request.headline()));
        user.setBiography(blankToNull(request.biography()));
        user.setPhotoUrl(blankToNull(request.photoUrl()));
        if (request.photoPlace() != null) {
            user.setPhotoSize(request.photoPlace().size());
            user.setPhotoX(request.photoPlace().x());
            user.setPhotoY(request.photoPlace().y());
        }
        user.setLinkedinUrl(blankToNull(request.linkedinUrl()));
        user.setGithubUrl(blankToNull(request.githubUrl()));
        return response(user);
    }

    @PostMapping(path = "/admin/profile/photo", consumes = "multipart/form-data")
    @Transactional
    OwnerProfileResponse uploadPhoto(Authentication authentication, @RequestParam("photo") MultipartFile photo) {
        User user = profileOf(authentication);
        user.setPhotoUrl(fileStorage.storeImage(photo, "admin-profile", FileStorage.Visibility.PUBLIC));
        return response(user);
    }

    /** On its own, so the switch doesn't save a half-written profile. */
    @PutMapping("/admin/profile/animated-timeline")
    @Transactional
    OwnerProfileResponse animateTimeline(Authentication authentication, @Valid @RequestBody AnimatedTimelineRequest request) {
        User user = profileOf(authentication);
        user.setAnimatedTimeline(request.animated());
        return response(user);
    }

    /** Replaces the public CV; the previous file is deleted so an outdated CV can't be opened anymore. */
    @PostMapping(path = "/admin/profile/cv", consumes = "multipart/form-data")
    @Transactional
    OwnerProfileResponse uploadCv(Authentication authentication, @RequestParam("cv") MultipartFile cv) {
        User user = profileOf(authentication);
        String previous = user.getCvUrl();
        user.setCvUrl(fileStorage.storePublicPdf(cv, "cv"));
        fileStorage.deletePublic(previous);
        return response(user);
    }

    @DeleteMapping("/admin/profile/cv")
    @Transactional
    OwnerProfileResponse deleteCv(Authentication authentication) {
        User user = profileOf(authentication);
        String previous = user.getCvUrl();
        user.setCvUrl(null);
        fileStorage.deletePublic(previous);
        return response(user);
    }

    private Optional<User> owner() {
        return userRepo.findFirstByAuthorities_AuthorityAndDisplayNameIsNotNullOrderByCreatedAtAsc(Role.ADMIN.authority());
    }

    /** Before anyone filled it in, whoever does it first becomes the owner. */
    private User profileOf(Authentication authentication) {
        return owner().or(() -> userRepo.findByEmailIgnoreCase(authentication.getName()))
                .orElseThrow(() -> new NotFoundException("Administrator not found."));
    }

    private static OwnerProfileResponse response(User user) {
        return new OwnerProfileResponse(user.getId(), user.getDisplayName(), user.getHeadline(),
                user.getBiography(), user.getPhotoUrl(),
                user.getPhotoSize() == null ? PhotoPlace.USUAL : new PhotoPlace(user.getPhotoSize(), user.getPhotoX(), user.getPhotoY()),
                user.isAnimatedTimeline(),
                user.getCvUrl(), user.getLinkedinUrl(), user.getGithubUrl());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
