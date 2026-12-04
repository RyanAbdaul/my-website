package com.ryan.personal_website_backend.course.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface LessonResourceRepo extends JpaRepository<LessonResource, UUID> {

    List<LessonResource> findByLessonIdOrderByOrderIndexAsc(UUID lessonId);

    @Query("SELECT r.lesson.id, COUNT(r) FROM LessonResource r WHERE r.lesson.course.id = :courseId GROUP BY r.lesson.id")
    List<Object[]> countByLessonForCourse(@Param("courseId") UUID courseId);
}

interface AssignmentRepo extends JpaRepository<Assignment, UUID> {

    List<Assignment> findByLessonIdOrderByOrderIndexAsc(UUID lessonId);

    @Query("SELECT a.lesson.id, COUNT(a) FROM Assignment a WHERE a.lesson.course.id = :courseId GROUP BY a.lesson.id")
    List<Object[]> countByLessonForCourse(@Param("courseId") UUID courseId);
}

interface AssignmentSubmissionRepo extends JpaRepository<AssignmentSubmission, UUID> {

    List<AssignmentSubmission> findByStudentIdAndAssignmentIdInOrderBySubmittedAtDesc(UUID studentId, Collection<UUID> assignmentIds);

    @EntityGraph(attributePaths = {"assignment", "assignment.lesson", "assignment.lesson.course"})
    List<AssignmentSubmission> findByStudentIdOrderBySubmittedAtDesc(UUID studentId);

    boolean existsByStudentIdAndAssignmentIdAndStatus(UUID studentId, UUID assignmentId, AssignmentSubmission.Status status);

    long countByStatus(AssignmentSubmission.Status status);

    long countByAssignmentIdAndStatus(UUID assignmentId, AssignmentSubmission.Status status);

    long countByAssignmentId(UUID assignmentId);

    long countByStudentIdAndAssignmentId(UUID studentId, UUID assignmentId);

    @EntityGraph(attributePaths = {"assignment", "assignment.lesson", "assignment.lesson.course"})
    @Query("""
            SELECT s FROM AssignmentSubmission s
            WHERE s.status IN :statuses
              AND (:courseId IS NULL OR s.assignment.lesson.course.id = :courseId)
            """)
    Page<AssignmentSubmission> search(@Param("statuses") Collection<AssignmentSubmission.Status> statuses,
                                      @Param("courseId") UUID courseId, Pageable pageable);
}
