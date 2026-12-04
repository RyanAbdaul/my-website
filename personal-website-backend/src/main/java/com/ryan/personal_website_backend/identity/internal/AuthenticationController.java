package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    AuthenticationResponse register(@Valid @RequestBody RegisterRequest request) {
        return authenticationService.registerStudent(request);
    }

    @PostMapping("/login")
    @RateLimit(RateLimitTier.STRICT)
    AuthenticationResponse login(@Valid @RequestBody LoginRequest request) {
        return authenticationService.login(request);
    }
}
