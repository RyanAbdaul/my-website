package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.WebLink;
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

/** What the sign-in page may offer. */
record AuthOptionsResponse(boolean passwordReset) {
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

record OwnerProfileResponse(UUID id, String name, String headline, String biography, String photoUrl,
                            String cvUrl, String linkedinUrl, String githubUrl) {
}

/** The CV is not here: it changes only through its own upload and delete endpoints. */
record UpdateOwnerProfileRequest(
        @NotBlank String name, String headline, String biography, String photoUrl,
        @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String linkedinUrl,
        @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String githubUrl) {
}
