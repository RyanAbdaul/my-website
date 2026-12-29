package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.JdbcTrashBin;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.TrashBin;
import com.ryan.personal_website_backend.shared.TrashedItem;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Courses and their outline in the trash. What was thrown away together shares one {@code deleted_at}, so only
 * the top item is listed and restoring it brings its content back. Restored items return to their old place.
 */
@Configuration
class CourseTrash {

    @Bean
    static TrashBin courseTrashBin(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "course", "courses");
    }

    /** Its courses are not part of it: they stay where they are. */
    @Bean
    static TrashBin pathTrashBin(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "path", "paths");
    }

    @Bean
    static TrashBin sectionTrashBin(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "section", "sections") {
            @Override
            public void restore(UUID id) {
                jdbc.update("UPDATE lessons SET deleted_at = NULL FROM units u, sections s "
                        + "WHERE lessons.unit_id = u.id AND u.section_id = s.id AND s.id = ? AND lessons.deleted_at = s.deleted_at", id);
                jdbc.update("UPDATE units SET deleted_at = NULL FROM sections s "
                        + "WHERE units.section_id = s.id AND s.id = ? AND units.deleted_at = s.deleted_at", id);
                putBack(jdbc, "sections", "course_id", id);
            }
        };
    }

    @Bean
    static TrashBin unitTrashBin(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "unit", "units") {
            @Override
            public List<TrashedItem> items() {
                return query("SELECT u.id, u.title, u.deleted_at FROM units u JOIN sections s ON s.id = u.section_id "
                        + "WHERE u.deleted_at IS NOT NULL AND u.deleted_at IS DISTINCT FROM s.deleted_at");
            }

            @Override
            public void restore(UUID id) {
                requireParent(jdbc, "SELECT s.deleted_at IS NULL FROM units u JOIN sections s ON s.id = u.section_id WHERE u.id = ?", id, "section");
                jdbc.update("UPDATE lessons SET deleted_at = NULL FROM units u "
                        + "WHERE lessons.unit_id = u.id AND u.id = ? AND lessons.deleted_at = u.deleted_at", id);
                putBack(jdbc, "units", "section_id", id);
            }
        };
    }

    @Bean
    static TrashBin lessonTrashBin(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "lesson", "lessons") {
            @Override
            public List<TrashedItem> items() {
                return query("SELECT l.id, l.title, l.deleted_at FROM lessons l LEFT JOIN units u ON u.id = l.unit_id "
                        + "WHERE l.deleted_at IS NOT NULL AND l.deleted_at IS DISTINCT FROM u.deleted_at");
            }

            @Override
            public void restore(UUID id) {
                requireParent(jdbc, "SELECT u.id IS NULL OR u.deleted_at IS NULL FROM lessons l LEFT JOIN units u ON u.id = l.unit_id WHERE l.id = ?", id, "unit");
                putBack(jdbc, "lessons", "unit_id", id);
            }
        };
    }

    private static void requireParent(JdbcTemplate jdbc, String parentIsThere, UUID id, String parent) {
        if (jdbc.queryForList(parentIsThere, Boolean.class, id).contains(false)) {
            throw new ConflictException("Its " + parent + " is in the trash too. Restore the " + parent + " first.");
        }
    }

    /** Back to its old place: whatever moved up when it was deleted moves down again. */
    private static void putBack(JdbcTemplate jdbc, String table, String parentColumn, UUID id) {
        jdbc.update("UPDATE %1$s SET order_index = %1$s.order_index + 1 FROM %1$s back WHERE back.id = ? AND back.deleted_at IS NOT NULL AND %1$s.deleted_at IS NULL AND %1$s.%2$s = back.%2$s AND %1$s.order_index >= back.order_index"
                .formatted(table, parentColumn), id);
        int restored = jdbc.update("""
                UPDATE %1$s SET deleted_at = NULL, order_index = LEAST(order_index,
                    (SELECT COALESCE(MAX(s.order_index), 0) + 1 FROM %1$s s WHERE s.%2$s = %1$s.%2$s AND s.deleted_at IS NULL))
                WHERE id = ? AND deleted_at IS NOT NULL""".formatted(table, parentColumn), id);
        if (restored == 0) throw new NotFoundException("This isn't in the trash any more.");
    }
}
