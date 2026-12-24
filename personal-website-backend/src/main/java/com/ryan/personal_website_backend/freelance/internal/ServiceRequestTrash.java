package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.shared.FileStorage;
import com.ryan.personal_website_backend.shared.JdbcTrashBin;
import com.ryan.personal_website_backend.shared.TrashedItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/** Clients' files leave the disk together with the request. */
@Component
class ServiceRequestTrash extends JdbcTrashBin {

    private final FileStorage storage;

    ServiceRequestTrash(JdbcTemplate jdbc, FileStorage storage) {
        super(jdbc, "service-request", "service_requests");
        this.storage = storage;
    }

    @Override
    public List<TrashedItem> items() {
        return query("SELECT id, full_name AS title, deleted_at FROM service_requests WHERE deleted_at IS NOT NULL");
    }

    @Override
    public void purge(Instant cutoff) {
        List<String> files = jdbc.queryForList("""
                SELECT f.file_key FROM service_request_files f JOIN service_requests r ON r.id = f.request_id
                WHERE r.deleted_at < ?
                UNION ALL
                SELECT f.file_key FROM service_message_files f JOIN service_messages m ON m.id = f.message_id
                JOIN service_requests r ON r.id = m.request_id WHERE r.deleted_at < ?""", String.class, Timestamp.from(cutoff), Timestamp.from(cutoff));
        super.purge(cutoff);
        files.forEach(storage::deletePrivate);
    }
}
