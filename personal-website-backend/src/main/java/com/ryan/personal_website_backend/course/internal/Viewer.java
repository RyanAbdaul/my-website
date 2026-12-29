package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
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

    /** Null for visitors who aren't signed in, and for an admin account without a student profile. */
    UUID studentIdOrNull(Authentication authentication) {
        return isSignedIn(authentication) ? studentDirectory.findByEmail(authentication.getName()).map(StudentRef::id).orElse(null) : null;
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
