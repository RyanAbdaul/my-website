package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Self-service endpoints for whoever is signed in. Nobody can address another user's account here. */
@RestController
@RequiredArgsConstructor
class AccountController {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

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

    /** Signs the account out everywhere else, like a password reset, and gives this browser a new sign-in to go on with. */
    @PutMapping("/account/password")
    @RateLimit(RateLimitTier.STRICT)
    @Transactional
    AuthenticationResponse changePassword(Authentication authentication, @Valid @RequestBody ChangePasswordRequest request) {
        User user = currentUser(authentication);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Your current password is incorrect.");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setSessionsValidFrom(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        return new AuthenticationResponse(jwtService.generateToken(user), user.role());
    }

    private User currentUser(Authentication authentication) {
        return userRepo.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new NotFoundException("Account not found."));
    }
}
