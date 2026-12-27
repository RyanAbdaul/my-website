package com.ryan.personal_website_backend.course.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    List<Assignment> findByLessonIdInOrderByOrderIndexAsc(Collection<UUID> lessonIds);

    @Query("SELECT a.lesson.id, COUNT(a) FROM Assignment a WHERE a.lesson.course.id = :courseId GROUP BY a.lesson.id")
    List<Object[]> countByLessonForCourse(@Param("courseId") UUID courseId);
}

interface AssignmentSubmissionRepo extends JpaRepository<AssignmentSubmission, UUID> {

    List<AssignmentSubmission> findByStudentIdAndAssignmentIdInOrderBySubmittedAtDesc(UUID studentId, Collection<UUID> assignmentIds);

    /** Answers whose lesson and course are not in the trash. */
    String LIVE = " JOIN FETCH s.assignment a JOIN FETCH a.lesson l JOIN FETCH l.course c WHERE l.deletedAt IS NULL AND c.deletedAt IS NULL ";

    @Query("SELECT s FROM AssignmentSubmission s" + LIVE + "AND s.studentId = :studentId ORDER BY s.submittedAt DESC")
    List<AssignmentSubmission> findByStudentIdOrderBySubmittedAtDesc(@Param("studentId") UUID studentId);

    @Query("SELECT s FROM AssignmentSubmission s" + LIVE + "AND s.id = :id")
    java.util.Optional<AssignmentSubmission> findLive(@Param("id") UUID id);

    /** [assignmentId, status] of every attempt, newest first, without the code. */
    @Query("SELECT s.assignment.id, s.status FROM AssignmentSubmission s WHERE s.studentId = :studentId ORDER BY s.submittedAt DESC")
    List<Object[]> statuses(@Param("studentId") UUID studentId);

    boolean existsByStudentIdAndAssignmentIdAndStatus(UUID studentId, UUID assignmentId, AssignmentSubmission.Status status);

    @Query("SELECT COUNT(s) FROM AssignmentSubmission s JOIN s.assignment a JOIN a.lesson l JOIN l.course c WHERE s.status = :status AND l.deletedAt IS NULL AND c.deletedAt IS NULL")
    long countByStatus(@Param("status") AssignmentSubmission.Status status);

    long countByAssignmentIdAndStatus(UUID assignmentId, AssignmentSubmission.Status status);

    long countByAssignmentId(UUID assignmentId);

    @Query("SELECT s.id FROM AssignmentSubmission s WHERE s.checkResult = 'WAITING' ORDER BY s.checkAskedAt")
    List<UUID> waitingForCheck();

    /** Does nothing when the check was asked for again in the meantime: that one has its own turn. */
    @Modifying
    @Query("UPDATE AssignmentSubmission s SET s.checkResult = :result, s.checkDetails = :details WHERE s.id = :id AND s.checkResult = 'WAITING' AND s.checkAskedAt = :askedAt")
    void saveCheck(@Param("id") UUID id, @Param("askedAt") java.time.Instant askedAt, @Param("result") AssignmentSubmission.Check result, @Param("details") String details);

    long countByStudentIdAndAssignmentId(UUID studentId, UUID assignmentId);

    @Query(value = "SELECT s FROM AssignmentSubmission s" + LIVE + "AND s.status IN :statuses AND s.checkResult IN :checks AND (:courseId IS NULL OR c.id = :courseId)",
            countQuery = """
            SELECT COUNT(s) FROM AssignmentSubmission s JOIN s.assignment a JOIN a.lesson l JOIN l.course c
            WHERE l.deletedAt IS NULL AND c.deletedAt IS NULL AND s.status IN :statuses
              AND s.checkResult IN :checks AND (:courseId IS NULL OR c.id = :courseId)
            """)
    Page<AssignmentSubmission> search(@Param("statuses") Collection<AssignmentSubmission.Status> statuses,
                                      @Param("checks") Collection<AssignmentSubmission.Check> checks,
                                      @Param("courseId") UUID courseId, Pageable pageable);
}
