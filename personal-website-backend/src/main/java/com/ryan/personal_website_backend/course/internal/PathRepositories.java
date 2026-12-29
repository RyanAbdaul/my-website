package com.ryan.personal_website_backend.course.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface CoursePathRepo extends JpaRepository<CoursePath, UUID> {

    List<CoursePath> findAllByOrderByOrderIndexAsc();

    @Query("SELECT DISTINCT course FROM CoursePath p JOIN p.courseIds course WHERE p.price > 0 AND p.kind = :kind AND p.status IN :statuses")
    List<UUID> coursesOfPaidPaths(@Param("kind") PathKind kind, @Param("statuses") Collection<PathStatus> statuses);
}

interface CourseProjectRepo extends JpaRepository<CourseProject, UUID> {

    Optional<CourseProject> findByCourseId(UUID courseId);

    /** Together with their courses; those in the trash are left out. */
    @Query("SELECT p FROM CourseProject p JOIN FETCH p.course c WHERE c.deletedAt IS NULL")
    List<CourseProject> findAllLive();

    @Query("SELECT p.course.id FROM CourseProject p WHERE p.course.id IN :courseIds")
    List<UUID> coursesWithProject(@Param("courseIds") Collection<UUID> courseIds);
}

interface ProjectSubmissionRepo extends JpaRepository<ProjectSubmission, UUID> {

    /** Projects whose course is not in the trash. */
    String LIVE = " JOIN FETCH s.project p JOIN FETCH p.course c WHERE c.deletedAt IS NULL ";

    List<ProjectSubmission> findByStudentIdAndProjectIdOrderBySubmittedAtDesc(UUID studentId, UUID projectId);

    boolean existsByStudentIdAndProjectIdAndStatus(UUID studentId, UUID projectId, AssignmentSubmission.Status status);

    boolean existsByProjectId(UUID projectId);

    /** The bosses a student has beaten, the first win first. */
    @Query("SELECT s FROM ProjectSubmission s" + LIVE + "AND s.studentId = :studentId AND s.status = 'APPROVED' ORDER BY s.reviewedAt")
    List<ProjectSubmission> wins(@Param("studentId") UUID studentId);

    @Query("SELECT s FROM ProjectSubmission s" + LIVE + "AND s.id = :id")
    Optional<ProjectSubmission> findLive(@Param("id") UUID id);

    @Query(value = "SELECT s FROM ProjectSubmission s" + LIVE + "AND s.status IN :statuses",
            countQuery = "SELECT COUNT(s) FROM ProjectSubmission s JOIN s.project p JOIN p.course c WHERE c.deletedAt IS NULL AND s.status IN :statuses")
    Page<ProjectSubmission> search(@Param("statuses") Collection<AssignmentSubmission.Status> statuses, Pageable pageable);
}
