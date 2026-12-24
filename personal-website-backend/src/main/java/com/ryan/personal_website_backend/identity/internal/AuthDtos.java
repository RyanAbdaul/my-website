package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.WebLink;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

record RegisterRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String password
) {
}

record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
}

/** What the sign-in page may offer. {@code humanCheckKey} is for the "I'm not a robot" box; null when there is none. */
record AuthOptionsResponse(boolean passwordReset, String humanCheckKey) {
}

/** {@code language}: "ar" for an Arabic email, anything else for English. */
record PasswordResetRequest(@NotBlank @Email String email, String language) {
}

record ConfirmPasswordResetRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String newPassword
) {
}

record AuthenticationResponse(String token, Role role) {
}

record CurrentUserResponse(UUID studentId, String name, String email, Role role) {
}

record UpdateAccountRequest(@NotBlank @Size(max = 120) String name) {
}

record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String newPassword
) {
}

/**
 * How the photo stands on the About page, in % of its square place.
 *
 * @param size 100 when the whole photo just fits
 * @param x    its middle, from the left
 * @param y    its bottom edge, from the top; 100 is on the ground
 */
record PhotoPlace(@NotNull @DecimalMin("20") @DecimalMax("250") Double size,
                  @NotNull @DecimalMin("-50") @DecimalMax("150") Double x,
                  @NotNull @DecimalMin("-50") @DecimalMax("200") Double y) {

    static final PhotoPlace USUAL = new PhotoPlace(100d, 50d, 100d);
}

record OwnerProfileResponse(UUID id, String name, String headline, String biography, String photoUrl, PhotoPlace photoPlace, boolean animatedTimeline,
                            String cvUrl, String linkedinUrl, String githubUrl) {
}

record AnimatedTimelineRequest(@NotNull Boolean animated) {
}

/** The CV is not here: it changes only through its own upload and delete endpoints. Without a photo place, that stays as it is. */
record UpdateOwnerProfileRequest(
        @NotBlank String name, String headline, String biography, String photoUrl, @Valid PhotoPlace photoPlace,
        @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String linkedinUrl,
        @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String githubUrl) {
}
