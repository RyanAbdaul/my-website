package com.ryan.personal_website_backend.shared;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Trash for a table with {@code id}, {@code title} and {@code deleted_at}. Plain SQL, because the entities
 * themselves never see deleted rows. Table names are constants of the modules, never input.
 */
public class JdbcTrashBin implements TrashBin {

    protected final JdbcTemplate jdbc;
    private final String kind;
    private final String table;

    public JdbcTrashBin(JdbcTemplate jdbc, String kind, String table) {
        this.jdbc = jdbc;
        this.kind = kind;
        this.table = table;
    }

    @Override
    public String kind() {
        return kind;
    }

    @Override
    public List<TrashedItem> items() {
        return query("SELECT id, title, deleted_at FROM " + table + " WHERE deleted_at IS NOT NULL");
    }

    protected final List<TrashedItem> query(String sql) {
        return jdbc.query(sql, (row, n) -> new TrashedItem(kind, row.getObject("id", UUID.class),
                row.getString("title"), row.getTimestamp("deleted_at").toInstant()));
    }

    @Override
    public void restore(UUID id) {
        try {
            int restored = jdbc.update("UPDATE " + table + " SET deleted_at = NULL WHERE id = ? AND deleted_at IS NOT NULL", id);
            if (restored == 0) throw notInTrash();
        } catch (DuplicateKeyException alreadyThere) {
            throw new ConflictException("The same item was added again since. Delete that one first.");
        }
    }

    @Override
    public void purge(Instant cutoff) {
        jdbc.update("DELETE FROM " + table + " WHERE deleted_at < ?", Timestamp.from(cutoff));
    }

    protected static NotFoundException notInTrash() {
        return new NotFoundException("This isn't in the trash any more.");
    }
}
