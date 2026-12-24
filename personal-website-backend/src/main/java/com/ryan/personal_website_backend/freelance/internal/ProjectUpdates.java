package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.NotFoundException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record UpdateView(UUID id, String text, Instant createdAt) {
}

record UpdateText(@NotBlank(message = "Write what is done first.") @Size(max = 300) String text) {
}

/** "The database is made and hosted": one line for every part that is done, which the client follows on their page. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ProjectUpdates {

    private final ServiceRequestRepo requests;
    private final JdbcTemplate jdbc;

    /** The newest first. */
    List<UpdateView> list(UUID requestId) {
        return jdbc.query("SELECT id, body, created_at FROM service_updates WHERE request_id = ? ORDER BY created_at DESC, id", (row, n) ->
                new UpdateView(row.getObject("id", UUID.class), row.getString("body"), row.getTimestamp("created_at").toInstant()), requestId);
    }

    @Transactional
    List<UpdateView> add(UUID requestId, UpdateText update) {
        about(requestId);
        jdbc.update("INSERT INTO service_updates (id, request_id, body, created_at) VALUES (?, ?, ?, clock_timestamp())", UUID.randomUUID(), requestId, update.text().trim());
        return list(requestId);
    }

    @Transactional
    List<UpdateView> edit(UUID requestId, UUID id, UpdateText update) {
        about(requestId);
        found(jdbc.update("UPDATE service_updates SET body = ? WHERE id = ? AND request_id = ?", update.text().trim(), id, requestId));
        return list(requestId);
    }

    @Transactional
    List<UpdateView> delete(UUID requestId, UUID id) {
        about(requestId);
        found(jdbc.update("DELETE FROM service_updates WHERE id = ? AND request_id = ?", id, requestId));
        return list(requestId);
    }

    private void about(UUID requestId) {
        ActivityNote.about(requests.findById(requestId).orElseThrow(() -> new NotFoundException("Request not found.")).getFullName());
    }

    private static void found(int rows) {
        if (rows == 0) throw new NotFoundException("Update not found.");
    }
}
