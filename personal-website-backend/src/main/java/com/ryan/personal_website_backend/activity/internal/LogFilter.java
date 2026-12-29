package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.RequestPath;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

/** Around everything else, so it also sees requests that security refuses. Writes down what people do, not what they only read. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@RequiredArgsConstructor
class LogFilter extends OncePerRequestFilter {

    private record Known(LogKind kind, String action) {
    }

    private static final Set<String> READING = Set.of("GET", "HEAD", "OPTIONS");
    private static final Set<String> IGNORED = Set.of("POST /site/events", "POST /services/requests/{id}/changes/preview", "POST /news/me/read");
    private static final String CLAUDE = "/mcp";
    private static final String LOGIN = "POST /auth/login";

    private static final Map<String, Known> KNOWN = Map.ofEntries(
            Map.entry(LOGIN, new Known(LogKind.SIGN_IN, SiteLog.SIGNED_IN)),
            Map.entry("POST /auth/students", new Known(LogKind.SIGN_IN, "Created an account")),
            Map.entry("POST /auth/password-reset", new Known(LogKind.SIGN_IN, "Asked for a new password")),
            Map.entry("POST /auth/password-reset/confirm", new Known(LogKind.SIGN_IN, SiteLog.NEW_PASSWORD)),
            Map.entry("PUT /account", new Known(LogKind.SIGN_IN, "Changed their name")),
            Map.entry("PUT /account/password", new Known(LogKind.SIGN_IN, SiteLog.CHANGED_PASSWORD)),
            Map.entry("POST /payments", new Known(LogKind.MONEY, SiteLog.PAID)),
            Map.entry("POST /payments/services/{requestId}", new Known(LogKind.MONEY, SiteLog.PAID)),
            Map.entry("POST /enrollments/courses/{courseId}/me", new Known(LogKind.LEARNING, "Joined a free course")),
            Map.entry("POST /access-codes/redeem", new Known(LogKind.LEARNING, SiteLog.USED_CODE)),
            Map.entry("PUT /progress/course/{courseId}/last-lesson", new Known(LogKind.LEARNING, "Opened a video")),
            Map.entry("PUT /progress/lesson/{lessonId}/me", new Known(LogKind.LEARNING, "Marked a video")),
            Map.entry("POST /assignments/{assignmentId}/submissions", new Known(LogKind.LEARNING, "Sent code for review")),
            Map.entry("POST /course-projects/{projectId}/submissions", new Known(LogKind.LEARNING, "Sent a project for review")),
            Map.entry("GET /lessons/{lessonId}/resources/{resourceId}/file", new Known(LogKind.LEARNING, "Downloaded a file")),
            Map.entry("POST /progress/course/{courseId}/certificate", new Known(LogKind.LEARNING, "Finished a course and made the certificate")),
            Map.entry("PUT /learning/week", new Known(LogKind.LEARNING, "Chose a weekly goal")),
            Map.entry("POST /reviews", new Known(LogKind.LEARNING, "Reviewed a course")),
            Map.entry("POST /feeds/{id}/comments", new Known(LogKind.LEARNING, "Commented on a short")),
            Map.entry("POST /events/{id}/signup", new Known(LogKind.LEARNING, "Signed up for an event")),
            Map.entry("DELETE /events/{id}/signup", new Known(LogKind.LEARNING, "Left an event")),
            Map.entry("POST /services/requests", new Known(LogKind.CLIENTS, "Asked for a service")),
            Map.entry("POST /services/requests/{id}/messages", new Known(LogKind.CLIENTS, "Wrote to you")),
            Map.entry("POST /services/requests/{id}/agree", new Known(LogKind.CLIENTS, "Agreed to the terms")),
            Map.entry("POST /services/requests/{id}/changes", new Known(LogKind.CLIENTS, "Asked to add something")),
            Map.entry("POST /services/requests/{id}/changes/{changeId}/answer", new Known(LogKind.CLIENTS, "Answered an offer")));

    private final SiteLog log;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain) throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } catch (IOException visitorLeft) {
            throw visitorLeft;
        } catch (ServletException | RuntimeException failure) {
            Throwable cause = failure instanceof ServletException && failure.getCause() != null ? failure.getCause() : failure;
            note(request, 500, cause.getClass().getSimpleName());
            throw failure;
        }
        note(request, response.getStatus(), null);
    }

    private void note(HttpServletRequest request, int status, String failure) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String line = request.getMethod() + " " + (pattern == null ? RequestPath.of(request) : pattern);
        // 503 is the closed site doing its work.
        if (status == 503 || IGNORED.contains(line)) return;
        Known known = KNOWN.get(line);
        boolean admin = RequestPath.of(request).startsWith("/admin/");
        String about = (String) request.getAttribute(ActivityNote.ATTRIBUTE);
        String actor = (String) request.getAttribute(ActivityNote.ACTOR);

        if (request.getAttribute(ActivityNote.BROKEN) instanceof String broken) write(request, LogKind.PROBLEM, SiteLog.NO_ROBOT_CHECK, broken, actor, status);
        if (RequestPath.of(request).startsWith(CLAUDE) && status < 500) {
            // What Claude does is written down task by task (ClaudeLog); here only those who weren't let in.
            if (status == 401 || status == 403 || status == 429) write(request, LogKind.PROBLEM, SiteLog.NOT_CLAUDE, null, actor, status);
        } else if (status >= 500) {
            write(request, LogKind.PROBLEM, SiteLog.SERVER_FAILED, line + (failure == null ? "" : ", " + failure), actor, status);
        } else if (status == 429) {
            write(request, LogKind.PROBLEM, SiteLog.TOO_MANY, known == null ? line : known.action(), actor, status);
        } else if (admin) {
            if (status == 403 && actor != null) write(request, LogKind.PROBLEM, SiteLog.NOT_ADMIN, line, actor, status); // the changes are in the admin's own log
        } else if (line.equals(LOGIN)) {
            boolean in = status < 400;
            if (in || status == 401) write(request, LogKind.SIGN_IN, in ? SiteLog.SIGNED_IN : SiteLog.WRONG_PASSWORD, in ? null : about, in ? about : null, status);
        } else if (known != null) {
            // A new account or password signs the person in, so the note is who they are.
            boolean account = actor == null && known.kind() == LogKind.SIGN_IN && status < 400;
            write(request, known.kind(), known.action(), account ? null : about, account ? about : actor, status);
        } else if (!READING.contains(request.getMethod()) && pattern != null) {
            write(request, LogKind.OTHER, line, about, actor, status);
        }
    }

    private void write(HttpServletRequest request, LogKind kind, String action, String item, String actor, int status) {
        Visitor visitor = Visitor.of(request);
        log.write(new LogEntry(Instant.now(), kind, action, item, actor, visitor.id(), visitor.address(), visitor.device(), null, status));
    }
}
