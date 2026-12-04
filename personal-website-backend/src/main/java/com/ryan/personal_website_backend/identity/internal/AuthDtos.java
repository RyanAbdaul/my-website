package com.ryan.personal_website_backend.identity.internal;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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

record OwnerProfileResponse(UUID id, String name, String headline, String biography, String photoUrl) {
}

record UpdateOwnerProfileRequest(@NotBlank String name, String headline, String biography, String photoUrl) {
}
