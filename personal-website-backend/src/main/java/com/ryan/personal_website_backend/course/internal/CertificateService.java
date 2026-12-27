package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.ForbiddenException;
import com.ryan.personal_website_backend.shared.Localized;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/** {@code studentName} is the name the account has now. */
record CertificateView(UUID id, String studentName, UUID courseId, @Localized String courseTitle, int lessonCount, Instant issuedAt) {
}

/** Certificates for students who watched every video of a course. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CertificateService {

    private final JdbcTemplate jdbc;
    private final ProgressRepo progressRepo;
    private final CurriculumService curriculum;
    private final EnrollmentService enrollments;

    /** Videos that are added later don't take it away. */
    @Transactional
    CertificateView issue(UUID studentId, UUID courseId) {
        List<UUID> known = jdbc.queryForList("SELECT id FROM course_certificates WHERE student_id = ? AND course_id = ?", UUID.class, studentId, courseId);
        if (!known.isEmpty()) return get(known.getFirst());
        if (!enrollments.hasAccess(studentId, courseId)) throw new ForbiddenException("You are not enrolled in this course.");
        List<UUID> lessons = curriculum.publishedLessons(courseId).stream().map(Lesson::getId).toList();
        if (lessons.isEmpty() || !new HashSet<>(progressRepo.completedLessonIds(studentId, courseId)).containsAll(lessons)) {
            throw new ConflictException("Watch every video of the course first.");
        }
        // Two clicks at once still make one certificate.
        jdbc.update("INSERT INTO course_certificates (id, student_id, course_id) VALUES (?, ?, ?) ON CONFLICT (student_id, course_id) DO NOTHING", UUID.randomUUID(), studentId, courseId);
        CertificateView made = get(jdbc.queryForObject("SELECT id FROM course_certificates WHERE student_id = ? AND course_id = ?", UUID.class, studentId, courseId));
        ActivityNote.about(made.courseTitle());
        return made;
    }

    CertificateView get(UUID id) {
        return jdbc.query("""
                        SELECT c.id, s.name, c.course_id, k.title, c.issued_at
                        FROM course_certificates c JOIN students s ON s.id = c.student_id JOIN courses k ON k.id = c.course_id
                        WHERE c.id = ?""", (row, n) -> {
                    UUID courseId = row.getObject(3, UUID.class);
                    return new CertificateView(row.getObject(1, UUID.class), row.getString(2), courseId, row.getString(4),
                            curriculum.publishedLessons(courseId).size(), row.getTimestamp(5).toInstant());
                }, id).stream().findFirst().orElseThrow(() -> new NotFoundException("This certificate does not exist."));
    }
}
