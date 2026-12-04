package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Resolves "who is asking" from the security context. */
@Component
@RequiredArgsConstructor
class Viewer {

    private final StudentDirectory studentDirectory;

    UUID studentId(Authentication authentication) {
        return studentDirectory.requireByEmail(authentication.getName()).id();
    }

    /** Null for anonymous visitors. */
    UUID studentIdOrNull(Authentication authentication) {
        return isSignedIn(authentication) ? studentId(authentication) : null;
    }

    static boolean isSignedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    static boolean isAdmin(Authentication authentication) {
        return isSignedIn(authentication) && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
