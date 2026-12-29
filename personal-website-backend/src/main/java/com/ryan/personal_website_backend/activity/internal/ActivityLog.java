package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Writes one line for every admin request that changed something. */
@Component
@RequiredArgsConstructor
class ActivityLog implements HandlerInterceptor, WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(ActivityLog.class);
    private static final Set<String> READING = Set.of("GET", "HEAD", "OPTIONS");

    /** Requests that change nothing worth remembering. */
    private static final Set<String> IGNORED = Set.of("/admin/notifications/{id}/read", "/admin/notifications/read-all", "/admin/push/test", "/admin/menu",
            "/admin/service-requests/{id}/messages/answered", "/admin/client-templates/{id}/use",
            "/admin/submissions/{submissionId}/check", "/admin/assignments/try-checks");

    private static final Map<String, String> ACTIONS = Map.ofEntries(
            Map.entry("POST /admin/payments/{id}/approve", "Approved a payment"),
            Map.entry("POST /admin/payments/{id}/reject", "Rejected a payment"),
            Map.entry("POST /admin/payments/{id}/refund", "Marked a payment as refunded"),
            Map.entry("PUT /admin/payment-settings", "Changed where payments go"),
            Map.entry("POST /admin/submissions/{submissionId}/review", "Reviewed code"),
            Map.entry("POST /admin/project-submissions/{submissionId}/review", "Reviewed a project"),
            Map.entry("PUT /admin/courses/{courseId}/boss", "Changed the boss or project of a course"),
            Map.entry("POST /admin/paths", "Created a path"),
            Map.entry("PUT /admin/paths/{pathId}", "Edited a path"),
            Map.entry("PUT /admin/paths/order", "Reordered the paths"),
            Map.entry("DELETE /admin/paths/{pathId}", "Deleted a path"),
            Map.entry("POST /admin/courses", "Created a course"),
            Map.entry("PUT /admin/courses/{courseId}", "Edited a course"),
            Map.entry("DELETE /admin/courses/{courseId}", "Deleted a course"),
            Map.entry("DELETE /admin/sections/{sectionId}", "Deleted a section"),
            Map.entry("DELETE /admin/units/{unitId}", "Deleted a unit"),
            Map.entry("POST /admin/units/{unitId}/lessons", "Added a video"),
            Map.entry("POST /admin/units/{unitId}/lessons/bulk", "Added videos"),
            Map.entry("PUT /admin/lessons/{lessonId}", "Edited a video"),
            Map.entry("PUT /admin/courses/{courseId}/lesson-lengths", "Filled in the lengths of videos"),
            Map.entry("DELETE /admin/lessons/{lessonId}", "Deleted a video"),
            Map.entry("POST /admin/articles", "Created an article"),
            Map.entry("PUT /admin/articles/{id}", "Edited an article"),
            Map.entry("DELETE /admin/articles/{id}", "Deleted an article"),
            Map.entry("POST /admin/feeds", "Added a short"),
            Map.entry("PUT /admin/feeds/{id}", "Edited a short"),
            Map.entry("DELETE /admin/feeds/{id}", "Deleted a short"),
            Map.entry("DELETE /admin/feeds/comments/{commentId}", "Deleted a comment"),
            Map.entry("POST /admin/events", "Created an event"),
            Map.entry("PUT /admin/events/{id}", "Edited an event"),
            Map.entry("DELETE /admin/events/{id}", "Deleted an event"),
            Map.entry("PUT /admin/service-requests/{id}", "Updated a service request"),
            Map.entry("POST /admin/service-requests/{id}/messages", "Wrote to a client"),
            Map.entry("POST /admin/service-requests/{id}/offers", "Made an offer to a client"),
            Map.entry("POST /admin/service-offers", "Made an offer to every client"),
            Map.entry("POST /admin/service-requests/{id}/changes/{changeId}/price", "Priced a client's wish"),
            Map.entry("POST /admin/service-requests/{id}/changes/{changeId}/status", "Updated a client's wish"),
            Map.entry("DELETE /admin/service-requests/{id}", "Deleted a service request"),
            Map.entry("POST /admin/service-requests/{id}/updates", "Told a client what is done"),
            Map.entry("PUT /admin/service-requests/{id}/updates/{updateId}", "Edited an update for a client"),
            Map.entry("DELETE /admin/service-requests/{id}/updates/{updateId}", "Deleted an update for a client"),
            Map.entry("POST /admin/client-templates", "Saved a template"),
            Map.entry("PUT /admin/client-templates/{id}", "Edited a template"),
            Map.entry("DELETE /admin/client-templates/{id}", "Deleted a template"),
            Map.entry("PUT /admin/service-prices", "Changed the service prices"),
            Map.entry("POST /admin/service-extras", "Added an extra"),
            Map.entry("POST /admin/service-packages", "Added a service"),
            Map.entry("PUT /admin/service-packages/{id}", "Edited a service"),
            Map.entry("PUT /admin/service-packages/order", "Reordered the services"),
            Map.entry("DELETE /admin/service-packages/{id}", "Deleted a service"),
            Map.entry("PUT /admin/translations", "Translated a text"),
            Map.entry("PUT /admin/pins", "Pinned something"),
            Map.entry("DELETE /admin/pins/{id}", "Removed a pin"),
            Map.entry("POST /admin/trash/{kind}/{id}/restore", "Restored something from the trash"),
            Map.entry("POST /admin/students", "Created a student account"),
            Map.entry("DELETE /admin/students/{studentId}", "Deleted a student account"),
            Map.entry("POST /admin/students/{studentId}/courses", "Gave a student a course"),
            Map.entry("DELETE /admin/students/{studentId}/courses/{courseId}", "Took a course away from a student"),
            Map.entry("POST /admin/access-codes", "Created an access code"),
            Map.entry("DELETE /admin/access-codes/{id}", "Deleted an access code"),
            Map.entry("POST /admin/push/subscriptions", "Turned on alerts for a device"),
            Map.entry("DELETE /admin/push/subscriptions/{id}", "Turned off alerts for a device"),
            Map.entry("POST /admin/claude-keys", "Made a key for Claude"),
            Map.entry("DELETE /admin/claude-keys/{id}", "Revoked a key of Claude"),
            Map.entry("PUT /admin/profile", "Edited the profile"),
            Map.entry("PUT /admin/profile/animated-timeline", "Switched the About page animation"),
            Map.entry("PUT /admin/site/status", "Opened or closed the site"),
            Map.entry("PUT /admin/site/social", "Changed the social links"),
            Map.entry("PUT /admin/site/hero", "Changed the home page art"));

    /** Whoever changes this can send the students' money to themselves. */
    private static final String MONEY_GOES_TO = "PUT /admin/payment-settings";

    private final JdbcTemplate jdbc;
    private final SiteLog siteLog;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/admin/**", "/linkedin/**");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception failure) {
        String path = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        if (failure != null || response.getStatus() >= 400 || READING.contains(request.getMethod()) || IGNORED.contains(path)) return;
        Principal who = request.getUserPrincipal();
        String line = request.getMethod() + " " + path;
        String action = ACTIONS.getOrDefault(line, line);
        try {
            insert(who == null ? "unknown" : who.getName(), action, (String) request.getAttribute(ActivityNote.ATTRIBUTE));
            if (line.equals(MONEY_GOES_TO)) {
                siteLog.warn("payments" + System.nanoTime(), "Your payment details were changed", "Payments now go where the new details say. If it wasn't you, close the site right away.", "/admin/payments/settings");
            }
        } catch (DataAccessException unavailable) {
            log.error("Could not record admin activity: {}", action, unavailable); // the change itself already happened
        }
    }

    /** For changes that don't come through the admin panel. */
    void write(String actor, String action, String item) {
        try {
            insert(actor, action, item);
        } catch (DataAccessException unavailable) {
            log.error("Could not record what {} did: {}", actor, action, unavailable);
        }
    }

    private void insert(String actor, String action, String item) {
        jdbc.update("INSERT INTO admin_activity (id, happened_at, actor, action, item) VALUES (?, now(), ?, ?, ?)", UUID.randomUUID(), cut(actor), cut(action), cut(item));
    }

    private static String cut(String text) {
        return text == null || text.length() <= 255 ? text : text.substring(0, 254) + "…";
    }
}
