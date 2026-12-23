package com.ryan.personal_website_backend.backoffice.internal;

import com.ryan.personal_website_backend.shared.TodayItem;
import com.ryan.personal_website_backend.shared.TodaySource;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** {@code waiting}: someone is waiting for an answer. {@code drafts}: only the admin's own unfinished work. */
record TodayResponse(List<TodayItem> waiting, List<TodayItem> drafts, BackupRun lastBackup) {
}

record BackupRun(Instant finishedAt, boolean ok, String detail) {
}

@RestController
@RequiredArgsConstructor
class TodayController {

    private final List<TodaySource> sources;
    private final JdbcTemplate jdbc;

    /** Oldest first. */
    @GetMapping("/admin/today")
    TodayResponse today() {
        List<TodayItem> items = sources.stream().flatMap(source -> source.today().stream())
                .sorted(Comparator.comparing(TodayItem::since)).toList();
        return new TodayResponse(items.stream().filter(item -> item.dueBy() != null).toList(),
                items.stream().filter(item -> item.dueBy() == null).toList(), lastBackup());
    }

    private BackupRun lastBackup() {
        return jdbc.query("SELECT finished_at, ok, detail FROM backup_runs ORDER BY finished_at DESC LIMIT 1",
                (row, n) -> new BackupRun(row.getTimestamp("finished_at").toInstant(), row.getBoolean("ok"), row.getString("detail")))
                .stream().findFirst().orElse(null);
    }
}
