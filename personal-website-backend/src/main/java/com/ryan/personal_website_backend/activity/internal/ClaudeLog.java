package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.activity.ClaudeDid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Changes that Claude made stand next to the admin's own; what it read or failed to do is in the other log. */
@Component
@RequiredArgsConstructor
class ClaudeLog {

    private final ActivityLog changes;
    private final SiteLog log;

    @EventListener
    void on(ClaudeDid task) {
        if (task.changed() && task.worked()) changes.write(task.actor(), task.action(), task.item());
        else log.write(new LogEntry(Instant.now(), LogKind.OTHER, task.action(), task.item(), task.actor(), null, null, null, null, task.worked() ? 200 : 400));
    }
}
