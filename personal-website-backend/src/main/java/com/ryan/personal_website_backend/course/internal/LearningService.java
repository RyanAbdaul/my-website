package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/** Lesson completion and "continue where you left off". */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class LearningService {

    private final ProgressRepo progressRepo;
    private final CourseProgressRepo courseProgressRepo;
    private final CurriculumService curriculum;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;

    CourseProgressResponse progress(UUID studentId, UUID courseId) {
        UUID lastLessonId = courseProgressRepo.lastLessonId(studentId, courseId).orElse(null);
        return new CourseProgressResponse(progressRepo.completedLessonIds(studentId, courseId), lastLessonId);
    }

    @Transactional
    CourseProgressResponse setCompletion(UUID studentId, UUID lessonId, boolean complete) {
        Lesson lesson = curriculum.publishedLesson(lessonId);
        UUID courseId = lesson.getCourse().getId();
        requireAccess(studentId, courseId);
        Progress progress = progressRepo.findByStudentIdAndLessonId(studentId, lessonId).orElseGet(() -> {
            Progress created = new Progress();
            created.setStudentId(studentId);
            created.setLesson(lesson);
            return created;
        });
        ActivityNote.about(lesson.getTitle() + (complete ? ": watched" : ": not watched yet"));
        if (!complete) progress.setCompletedAt(null);
        else if (!Boolean.TRUE.equals(progress.getIsComplete())) progress.setCompletedAt(Instant.now());
        progress.setIsComplete(complete);
        progressRepo.save(progress);
        return progress(studentId, courseId);
    }

    @Transactional
    CourseProgressResponse setLastLesson(UUID studentId, UUID courseId, UUID lessonId) {
        requireAccess(studentId, courseId);
        Lesson lesson = curriculum.publishedLesson(lessonId);
        if (!lesson.getCourse().getId().equals(courseId)) {
            throw new ForbiddenException("This lesson does not belong to the course.");
        }
        ActivityNote.about(lesson.getTitle() + ", " + lesson.getCourse().getTitle());
        CourseProgress courseProgress = courseProgressRepo.findByStudentIdAndCourseId(studentId, courseId)
                .orElseGet(() -> {
                    CourseProgress created = new CourseProgress();
                    created.setStudentId(studentId);
                    created.setCourse(catalog.require(courseId, true));
                    return created;
                });
        courseProgress.setLastLesson(lesson);
        courseProgressRepo.save(courseProgress);
        return progress(studentId, courseId);
    }

    private void requireAccess(UUID studentId, UUID courseId) {
        if (!enrollments.hasAccess(studentId, courseId)) {
            throw new ForbiddenException("You are not enrolled in this course.");
        }
    }
}
