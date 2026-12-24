package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
class AuthenticationController {

    private final AuthenticationService authenticationService;
    private final PasswordResetService passwordReset;
    private final PasswordResetMailer passwordResetMailer;
    private final HumanCheck humanCheck;

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    AuthenticationResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        humanCheck.require(http);
        return authenticationService.registerStudent(request);
    }

    @PostMapping("/login")
    @RateLimit(RateLimitTier.STRICT)
    AuthenticationResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        humanCheck.require(http);
        return authenticationService.login(request);
    }

    @GetMapping("/options")
    AuthOptionsResponse options() {
        return new AuthOptionsResponse(passwordResetMailer.configured(), humanCheck.siteKey());
    }

    /** Always the same answer, whether or not the account exists. */
    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RateLimit(RateLimitTier.STRICT)
    void requestPasswordReset(@Valid @RequestBody PasswordResetRequest request, HttpServletRequest http) {
        humanCheck.require(http);
        passwordReset.request(request);
    }

    @PostMapping("/password-reset/confirm")
    @RateLimit(RateLimitTier.STRICT)
    AuthenticationResponse confirmPasswordReset(@Valid @RequestBody ConfirmPasswordResetRequest request) {
        return passwordReset.confirm(request);
    }
}
