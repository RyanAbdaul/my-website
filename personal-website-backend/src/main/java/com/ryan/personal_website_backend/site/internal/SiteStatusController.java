package com.ryan.personal_website_backend.site.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.RequestPath;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * @param messageEn     what visitors read; null for the page's own words
 * @param opensAt       when they can come back; null when that isn't known
 * @param opensByItself opens at that time without the admin
 */
record SiteStatus(boolean closed, @Size(max = 500) String messageEn, @Size(max = 500) String messageAr, Instant opensAt, boolean opensByItself) {

    boolean closedNow() {
        return closed && !(opensByItself && opensAt != null && !Instant.now().isBefore(opensAt));
    }
}

/** Whether the site is open. Kept in memory, because every single request asks. */
@Component
@RequiredArgsConstructor
class SiteDoor {

    private final JdbcTemplate jdbc;
    private volatile SiteStatus current;

    SiteStatus status() {
        SiteStatus known = current;
        if (known == null) {
            known = jdbc.queryForObject("SELECT * FROM site_status WHERE id = 1", (row, n) -> {
                Timestamp opensAt = row.getTimestamp("opens_at");
                return new SiteStatus(row.getBoolean("closed"), row.getString("message_en"), row.getString("message_ar"),
                        opensAt == null ? null : opensAt.toInstant(), row.getBoolean("opens_by_itself"));
            });
            current = known;
        }
        return known;
    }

    synchronized SiteStatus change(SiteStatus next) {
        jdbc.update("UPDATE site_status SET closed = ?, message_en = ?, message_ar = ?, opens_at = ?, opens_by_itself = ?, changed_at = now() WHERE id = 1",
                next.closed(), next.messageEn(), next.messageAr(), next.opensAt() == null ? null : Timestamp.from(next.opensAt()), next.opensByItself());
        current = next;
        return next;
    }
}

@RestController
@RequiredArgsConstructor
class SiteStatusController {

    private final SiteDoor door;

    /** For everyone, also while the site is closed. */
    @GetMapping("/site/status")
    SiteStatus status() {
        SiteStatus status = door.status();
        return status.closedNow() ? status : new SiteStatus(false, null, null, null, false);
    }

    /** The admin's own words and time stay saved while the site is open. */
    @GetMapping("/admin/site/status")
    SiteStatus settings() {
        SiteStatus status = door.status();
        return new SiteStatus(status.closedNow(), status.messageEn(), status.messageAr(), status.opensAt(), status.opensByItself());
    }

    @PutMapping("/admin/site/status")
    SiteStatus change(@Valid @RequestBody SiteStatus request) {
        if (request.closed()) {
            if (request.opensAt() != null && !request.opensAt().isAfter(Instant.now())) throw new BadRequestException("Choose a time that is still to come.");
            if (request.opensByItself() && request.opensAt() == null) throw new BadRequestException("Choose when the site opens again.");
        }
        ActivityNote.about(request.closed() ? "Closed for visitors" : "Open for visitors");
        return door.change(new SiteStatus(request.closed(), text(request.messageEn()), text(request.messageAr()), request.opensAt(), request.opensByItself()));
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

/** While the site is closed, only the admin gets an answer. Runs after security, so it knows who is asking. */
@Component
@Order(-50)
@RequiredArgsConstructor
class ClosedSiteFilter extends OncePerRequestFilter {

    /** The page visitors see, the admin's way in, and the checks that the server itself is alive. */
    private static final Set<String> OPEN = Set.of("/site/status", "/auth/login", "/auth/options", "/actuator/health", "/linkedin/callback");

    private final SiteDoor door;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain) throws ServletException, IOException {
        SiteStatus status = door.status();
        String path = RequestPath.of(request);
        // Pictures are public anyway, and the admin panel shows them without a token.
        if (!status.closedNow() || OPEN.contains(path) || path.startsWith("/uploads/") || request.getMethod().equals("OPTIONS") || isAdmin()) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        if (status.opensAt() != null) {
            response.setHeader("Retry-After", String.valueOf(Math.max(60, Duration.between(Instant.now(), status.opensAt()).toSeconds())));
        }
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"The site is closed for a short while. Please come back later.\",\"closed\":true}");
    }

    private static boolean isAdmin() {
        Authentication who = SecurityContextHolder.getContext().getAuthentication();
        return who != null && who.getAuthorities().stream().anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
