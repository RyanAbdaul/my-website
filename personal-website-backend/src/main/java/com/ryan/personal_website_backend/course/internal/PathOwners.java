package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who has which path, and the courses that open because of it. Plain SQL: opening a course for everybody who has a path
 * is one statement, however many they are. Call it inside a transaction.
 */
@Component
@RequiredArgsConstructor
class PathOwners {

    private static final List<String> READY = Arrays.stream(CourseStatus.values()).filter(CourseStatus::listed).map(Enum::name).toList();

    private final NamedParameterJdbcTemplate jdbc;
    private final EntityManager entities;

    Set<UUID> pathsOf(UUID studentId) {
        if (studentId == null) return Set.of();
        return new HashSet<>(jdbc.queryForList("SELECT path_id FROM path_owners WHERE student_id = :student", Map.of("student", studentId), UUID.class));
    }

    /** Path id → how many have it. */
    Map<UUID, Long> counts() {
        Map<UUID, Long> counts = new HashMap<>();
        jdbc.query("SELECT path_id, count(*) FROM path_owners GROUP BY path_id", row -> {
            counts.put(row.getObject(1, UUID.class), row.getLong(2));
        });
        return counts;
    }

    void add(UUID pathId, UUID studentId) {
        jdbc.update("INSERT INTO path_owners (path_id, student_id) VALUES (:path, :student) ON CONFLICT DO NOTHING", Map.of("path", pathId, "student", studentId));
    }

    /** Opens those of the courses that are ready, for everybody who has them in a path. */
    void open(Collection<UUID> courseIds) {
        open(courseIds, "", new MapSqlParameterSource());
    }

    /** The same, for one student. */
    void open(Collection<UUID> courseIds, UUID studentId) {
        open(courseIds, " AND o.student_id = :student", new MapSqlParameterSource("student", studentId));
    }

    private void open(Collection<UUID> courseIds, String who, MapSqlParameterSource values) {
        if (courseIds.isEmpty()) return;
        entities.flush(); // what JPA has changed and not written yet, such as the courses of the path
        jdbc.update("""
                INSERT INTO enrollments (id, student_id, course_id, source, created_time, enrolled_at)
                SELECT gen_random_uuid(), has.student_id, has.course_id, 'PATH', now(), now()
                FROM (SELECT DISTINCT o.student_id, c.id AS course_id
                      FROM path_owners o
                      JOIN path_courses pc ON pc.path_id = o.path_id
                      JOIN courses c ON c.id = pc.course_id AND c.deleted_at IS NULL AND c.status IN (:ready)
                      WHERE c.id IN (:courses)""" + who + """
                ) has
                ON CONFLICT (student_id, course_id) DO NOTHING""", values.addValue("ready", READY).addValue("courses", courseIds));
    }

    /** Takes the path away, and its courses with it, except those that came in another way or are in another path of the student. */
    void remove(UUID pathId, UUID studentId) {
        entities.flush();
        Map<String, UUID> values = Map.of("path", pathId, "student", studentId);
        if (jdbc.update("DELETE FROM path_owners WHERE path_id = :path AND student_id = :student", values) == 0) return;
        jdbc.update("""
                DELETE FROM enrollments e
                WHERE e.student_id = :student AND e.source = 'PATH'
                  AND e.course_id IN (SELECT course_id FROM path_courses WHERE path_id = :path)
                  AND NOT EXISTS (SELECT 1 FROM path_owners o JOIN path_courses pc ON pc.path_id = o.path_id
                                  WHERE o.student_id = :student AND pc.course_id = e.course_id)""", values);
    }
}
