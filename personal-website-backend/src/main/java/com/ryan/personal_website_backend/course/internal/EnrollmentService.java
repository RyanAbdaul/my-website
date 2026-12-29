package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.AccessSource;
import com.ryan.personal_website_backend.course.CourseAccess;
import com.ryan.personal_website_backend.course.StudentEnrollment;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class EnrollmentService implements CourseAccess {

    private final EnrollmentRepo enrollmentRepo;
    private final ProgressRepo progressRepo;
    private final CourseProgressRepo courseProgressRepo;
    private final CatalogService catalog;
    private final CoursePrices prices;
    private final StudentDirectory studentDirectory;

    // ------------------------------------------------------------ CourseAccess API

    @Override
    public boolean hasAccess(UUID studentId, UUID courseId) {
        return studentId != null && enrollmentRepo.existsByStudentIdAndCourseId(studentId, courseId);
    }

    @Override
    @Transactional
    public void grant(UUID studentId, UUID courseId, AccessSource source) {
        studentDirectory.require(studentId);
        Course course = catalog.require(courseId, true);
        if (!enrollmentRepo.existsByStudentIdAndCourseId(studentId, courseId)) {
            enrollmentRepo.save(new Enrollment(studentId, course, source));
        }
    }

    @Override
    @Transactional
    public void revoke(UUID studentId, UUID courseId) {
        enrollmentRepo.findByStudentIdAndCourseId(studentId, courseId).ifPresent(enrollmentRepo::delete);
    }

    @Override
    public List<StudentEnrollment> enrollmentsOf(UUID studentId) {
        List<Enrollment> enrollments = enrollmentRepo.findByStudentIdOrderByEnrolledAtDesc(studentId);
        Map<UUID, long[]> stats = catalog.lessonStats(enrollments.stream().map(e -> e.getCourse().getId()).toList());
        Map<UUID, Long> completed = completedByCourse(studentId);
        return enrollments.stream().map(e -> new StudentEnrollment(
                e.getId(), e.getCourse().getId(), e.getCourse().getTitle(), e.getSource(),
                e.getEnrolledAt() == null ? null : e.getEnrolledAt().toInstant(),
                completed.getOrDefault(e.getCourse().getId(), 0L).intValue(),
                (int) stats.getOrDefault(e.getCourse().getId(), new long[2])[0]
        )).toList();
    }

    @Override
    public Map<UUID, Long> enrollmentCounts(Collection<UUID> studentIds) {
        if (studentIds.isEmpty()) return Map.of();
        return enrollmentRepo.countByStudent(studentIds).stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
    }

    @Override
    public long totalEnrollments() {
        return enrollmentRepo.countInExistingCourses();
    }

    // ------------------------------------------------------------ student self-service

    @Transactional
    void enrollInFreeCourse(UUID studentId, UUID courseId) {
        Course course = catalog.require(courseId, false);
        ActivityNote.about(course.getTitle());
        if (!course.getStatus().joinable()) throw new BadRequestException("This course is not open for enrollment.");
        if (!prices.isFree(course)) {
            throw new BadRequestException(course.hasPrice() ? "This is a paid course. Please submit a payment to get access."
                    : "This course comes with a paid path. Buy the path to open it.");
        }
        if (enrollmentRepo.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ConflictException("You are already enrolled in this course.");
        }
        enrollmentRepo.save(new Enrollment(studentId, course, AccessSource.FREE));
    }

    /** Newest first. */
    List<Course> coursesOf(UUID studentId) {
        return enrollmentRepo.findByStudentIdOrderByEnrolledAtDesc(studentId).stream().map(Enrollment::getCourse).toList();
    }

    List<MyCourseResponse> myCourses(UUID studentId) {
        List<Enrollment> enrollments = enrollmentRepo.findByStudentIdOrderByEnrolledAtDesc(studentId);
        Map<UUID, CourseResponse> courses = catalog.toResponses(enrollments.stream().map(Enrollment::getCourse).toList()).stream()
                .collect(Collectors.toMap(CourseResponse::id, Function.identity()));
        Map<UUID, Long> completed = completedByCourse(studentId);
        return enrollments.stream().map(e -> {
            UUID courseId = e.getCourse().getId();
            UUID lastLessonId = courseProgressRepo.lastLessonId(studentId, courseId).orElse(null);
            return new MyCourseResponse(
                    courses.get(courseId),
                    e.getSource(), e.getEnrolledAt() == null ? null : e.getEnrolledAt().toInstant(),
                    completed.getOrDefault(courseId, 0L).intValue(), lastLessonId);
        }).toList();
    }

    // ------------------------------------------------------------ admin

    List<CourseEnrollmentRow> enrollmentsOfCourse(UUID courseId) {
        catalog.require(courseId, true);
        List<Enrollment> enrollments = enrollmentRepo.findByCourseIdOrderByEnrolledAtDesc(courseId);
        Map<UUID, StudentRef> students = studentDirectory.findAllById(
                enrollments.stream().map(Enrollment::getStudentId).collect(Collectors.toSet()));
        return enrollments.stream().map(e -> {
            StudentRef student = students.get(e.getStudentId());
            return new CourseEnrollmentRow(e.getId(), e.getStudentId(),
                    student == null ? "Deleted student" : student.name(),
                    student == null ? null : student.email(), e.getSource(),
                    e.getEnrolledAt() == null ? null : e.getEnrolledAt().toInstant());
        }).toList();
    }

    private Map<UUID, Long> completedByCourse(UUID studentId) {
        return progressRepo.completedCountByCourse(studentId).stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
    }
}
