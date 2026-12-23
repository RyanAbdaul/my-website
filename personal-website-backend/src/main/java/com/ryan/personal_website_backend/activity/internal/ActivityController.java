package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.shared.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record ActivityRow(UUID id, Instant at, String actor, String action, String item) {
}

@RestController
@RequiredArgsConstructor
class ActivityController {

    private static final int SIZE = 50;

    private final JdbcTemplate jdbc;

    @GetMapping("/admin/activity")
    PageResponse<ActivityRow> list(@RequestParam(defaultValue = "0") int page) {
        int number = Math.max(page, 0);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM admin_activity", Long.class);
        List<ActivityRow> rows = jdbc.query("SELECT * FROM admin_activity ORDER BY happened_at DESC, id LIMIT ? OFFSET ?", (row, n) ->
                new ActivityRow(row.getObject("id", UUID.class), row.getTimestamp("happened_at").toInstant(),
                        row.getString("actor"), row.getString("action"), row.getString("item")), SIZE, (long) number * SIZE);
        long count = total == null ? 0 : total;
        return new PageResponse<>(rows, number, SIZE, count, (int) Math.ceilDiv(count, SIZE));
    }
}
