package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.shared.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What a browser reports; a few of them arrive together.
 *
 * @param label the words on the button, or the title of the page
 * @param ago   how many milliseconds before sending it happened
 */
record BrowserEvent(@NotNull Type type, @Size(max = 200) String label, @Size(max = 200) String path, @Min(0) @Max(600_000) Integer ago) {
    enum Type {VIEW, CLICK, SIGN_OUT}
}

record BrowserEvents(@NotNull @Size(max = 40) List<@NotNull @Valid BrowserEvent> events) {
}

/** @param name the account's name, when there is one */
record LogRow(UUID id, Instant at, String kind, String action, String item, String actor, String name, String visitor, String address, String device, String path, Integer status) {
}

@RestController
@RequiredArgsConstructor
class SiteLogController {

    private static final int SIZE = 50;
    /** Both logs as one. */
    private static final String ALL = """
            (SELECT id, happened_at, kind, action, item, actor, visitor, address, device, path, status FROM site_log
             UNION ALL SELECT id, happened_at, 'ADMIN', action, item, actor, NULL, NULL, NULL, NULL, NULL FROM admin_activity) l
            LEFT JOIN users u ON lower(u.email) = lower(l.actor) LEFT JOIN students s ON s.user_id = u.id""";

    private final JdbcTemplate jdbc;
    private final SiteLog log;

    /** Clicks and page views. Anyone can send them, so they are only ever shown, never relied on. */
    @PostMapping("/site/events")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void report(@Valid @RequestBody BrowserEvents request, Authentication authentication, HttpServletRequest http) {
        Visitor visitor = Visitor.of(http);
        String actor = authentication == null ? null : authentication.getName();
        // The admin's own browsing would only be in the way.
        boolean admin = authentication != null && authentication.getAuthorities().stream().anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        Instant now = Instant.now();
        for (BrowserEvent event : request.events()) {
            boolean out = event.type() == BrowserEvent.Type.SIGN_OUT;
            if (admin && !out) continue;
            String action = out ? "Signed out" : event.type() == BrowserEvent.Type.VIEW ? "Opened a page" : "Clicked";
            log.write(new LogEntry(now.minusMillis(event.ago() == null ? 0 : event.ago()), out ? LogKind.SIGN_IN : LogKind.BROWSING, action, blankToNull(event.label()), actor, visitor.id(), visitor.address(), visitor.device(),
                    blankToNull(event.path()), null));
        }
    }

    /** @param kind one kind, {@code ALL}, or nothing for everything except clicks and page views */
    @GetMapping("/admin/log")
    PageResponse<LogRow> list(@RequestParam(defaultValue = "") String kind, @RequestParam(name = "q", defaultValue = "") String query, @RequestParam(defaultValue = "0") int page) {
        List<Object> values = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE TRUE");
        if (kind.isBlank()) {
            where.append(" AND l.kind <> 'BROWSING'");
        } else if (!kind.equals("ALL")) {
            where.append(" AND l.kind = ?");
            values.add(kind);
        }
        if (!query.isBlank()) {
            where.append(" AND strpos(lower(concat_ws(' ', l.action, l.item, l.actor, s.name, u.display_name, l.visitor, l.address, l.device, l.path)), lower(?)) > 0");
            values.add(query.trim());
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM " + ALL + where, Long.class, values.toArray());
        long count = total == null ? 0 : total;
        int number = Math.max(page, 0);
        values.add(SIZE);
        values.add((long) number * SIZE);
        List<LogRow> rows = jdbc.query("SELECT l.*, COALESCE(s.name, u.display_name) AS name FROM " + ALL + where + " ORDER BY l.happened_at DESC, l.id LIMIT ? OFFSET ?", (row, n) ->
                new LogRow(row.getObject("id", UUID.class), row.getTimestamp("happened_at").toInstant(), row.getString("kind"), row.getString("action"), row.getString("item"),
                        row.getString("actor"), row.getString("name"), row.getString("visitor"), row.getString("address"), row.getString("device"), row.getString("path"),
                        row.getObject("status", Integer.class)), values.toArray());
        return new PageResponse<>(rows, number, SIZE, count, (int) Math.ceilDiv(count, SIZE));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
