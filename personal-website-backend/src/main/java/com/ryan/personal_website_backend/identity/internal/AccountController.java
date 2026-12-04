package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Self-service endpoints for whoever is signed in. Nobody can address another user's account here. */
@RestController
@RequiredArgsConstructor
class AccountController {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    /** Kept at {@code /auth/me} because the frontend already calls it on start-up. */
    @GetMapping({"/auth/me", "/account"})
    @Transactional(readOnly = true)
    CurrentUserResponse me(Authentication authentication) {
        User user = currentUser(authentication);
        Student student = user.getStudent();
        return new CurrentUserResponse(
                student == null ? null : student.getId(),
                student == null ? user.getDisplayName() : student.getName(),
                user.getEmail(),
                user.role());
    }

    @PutMapping("/account")
    @Transactional
    CurrentUserResponse update(Authentication authentication, @Valid @RequestBody UpdateAccountRequest request) {
        User user = currentUser(authentication);
        if (user.getStudent() != null) user.getStudent().setName(request.name().trim());
        return me(authentication);
    }

    @PutMapping("/account/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest request) {
        User user = currentUser(authentication);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Your current password is incorrect.");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    private User currentUser(Authentication authentication) {
        return userRepo.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new NotFoundException("Account not found."));
    }
}
