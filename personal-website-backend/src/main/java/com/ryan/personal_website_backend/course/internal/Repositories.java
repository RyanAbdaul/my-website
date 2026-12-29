package com.ryan.personal_website_backend.course.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface CourseRepo extends JpaRepository<Course, UUID> {

    @Query("""
            SELECT c FROM Course c
            WHERE c.status IN :statuses
              AND (:title = '' OR LOWER(c.title) LIKE CONCAT('%', :title, '%'))
              AND (:minPrice IS NULL OR c.price >= :minPrice)
              AND (:maxPrice IS NULL OR c.price <= :maxPrice)
            ORDER BY c.createTime DESC
            """)
    List<Course> search(@Param("statuses") Collection<CourseStatus> statuses,
                        @Param("title") String lowerCaseTitle,
                        @Param("minPrice") java.math.BigDecimal minPrice,
                        @Param("maxPrice") java.math.BigDecimal maxPrice);

    List<Course> findAllByOrderByCreateTimeDesc();

    List<Course> findByStatusOrderByCreateTimeAsc(CourseStatus status, org.springframework.data.domain.Pageable pageable);
}

interface SectionRepo extends JpaRepository<Section, UUID> {

    List<Section> findByCourseIdOrderByOrderIndexAsc(UUID courseId);
}

interface UnitRepo extends JpaRepository<Unit, UUID> {

    @Query("SELECT u FROM Unit u WHERE u.section.course.id = :courseId")
    List<Unit> findByCourseId(@Param("courseId") UUID courseId);

    List<Unit> findBySectionIdOrderByOrderIndexAsc(UUID sectionId);
}

interface LessonRepo extends JpaRepository<Lesson, UUID> {

    List<Lesson> findByCourseId(UUID courseId);

    List<Lesson> findByUnitIdOrderByOrderIndexAsc(UUID unitId);

    List<Lesson> findByCourseIdAndUnitIsNullOrderByOrderIndexAsc(UUID courseId);

    long countByCourseId(UUID courseId);

    @Query("SELECT l FROM Lesson l JOIN FETCH l.course c WHERE l.draft = true AND c.deletedAt IS NULL ORDER BY l.createTime ASC")
    List<Lesson> drafts(org.springframework.data.domain.Pageable pageable);

    /** The minutes are 0 while a video's length is missing: a total of only some videos would be wrong. */
    @Query("""
            SELECT l.course.id, COUNT(l),
                CASE WHEN SUM(CASE WHEN l.durationMinutes IS NULL AND l.videoLink IS NOT NULL THEN 1 ELSE 0 END) > 0 THEN 0 ELSE COALESCE(SUM(l.durationMinutes), 0) END
            FROM Lesson l WHERE l.course.id IN :courseIds AND l.draft = false GROUP BY l.course.id""")
    List<Object[]> statsByCourse(@Param("courseIds") Collection<UUID> courseIds);
}

interface EnrollmentRepo extends JpaRepository<Enrollment, UUID> {

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.course c WHERE e.studentId = :studentId AND c.deletedAt IS NULL ORDER BY e.enrolledAt DESC")
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(@Param("studentId") UUID studentId);

    List<Enrollment> findByCourseIdOrderByEnrolledAtDesc(UUID courseId);

    Optional<Enrollment> findByStudentIdAndCourseId(UUID studentId, UUID courseId);

    boolean existsByStudentIdAndCourseId(UUID studentId, UUID courseId);

    @Query("SELECT e.course.id FROM Enrollment e WHERE e.studentId = :studentId")
    List<UUID> courseIdsOf(@Param("studentId") UUID studentId);

    @Query("SELECT e.studentId, COUNT(e) FROM Enrollment e JOIN e.course c WHERE e.studentId IN :studentIds AND c.deletedAt IS NULL GROUP BY e.studentId")
    List<Object[]> countByStudent(@Param("studentIds") Collection<UUID> studentIds);

    @Query("SELECT e.course.id, COUNT(e) FROM Enrollment e GROUP BY e.course.id")
    List<Object[]> countByCourse();

    @Query("SELECT COUNT(e) FROM Enrollment e JOIN e.course c WHERE c.deletedAt IS NULL")
    long countInExistingCourses();
}

interface ProgressRepo extends JpaRepository<Progress, UUID> {

    Optional<Progress> findByStudentIdAndLessonId(UUID studentId, UUID lessonId);

    @Query("SELECT l.id FROM Progress p JOIN p.lesson l WHERE p.studentId = :studentId AND l.course.id = :courseId AND p.isComplete = true AND l.deletedAt IS NULL AND l.draft = false")
    List<UUID> completedLessonIds(@Param("studentId") UUID studentId, @Param("courseId") UUID courseId);

    @Query("SELECT l.course.id, COUNT(p) FROM Progress p JOIN p.lesson l WHERE p.studentId = :studentId AND p.isComplete = true AND l.deletedAt IS NULL AND l.draft = false GROUP BY l.course.id")
    List<Object[]> completedCountByCourse(@Param("studentId") UUID studentId);
}

interface CourseProgressRepo extends JpaRepository<CourseProgress, UUID> {

    Optional<CourseProgress> findByStudentIdAndCourseId(UUID studentId, UUID courseId);

    /** Where to continue; empty when that lesson was deleted or taken back to a draft. */
    @Query("SELECT l.id FROM CourseProgress p JOIN p.lastLesson l WHERE p.studentId = :studentId AND p.course.id = :courseId AND l.deletedAt IS NULL AND l.draft = false")
    Optional<UUID> lastLessonId(@Param("studentId") UUID studentId, @Param("courseId") UUID courseId);
}

interface ReviewRepo extends JpaRepository<Review, UUID> {

    List<Review> findByCourseIdOrderByCreateTimeDesc(UUID courseId);

    boolean existsByStudentIdAndCourseId(UUID studentId, UUID courseId);
}

interface AccessCodeRepo extends JpaRepository<AccessCode, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    /** Row lock so two students cannot both take the last redemption. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccessCode a JOIN FETCH a.course WHERE UPPER(a.code) = UPPER(:code) AND a.course.deletedAt IS NULL")
    Optional<AccessCode> lockByCode(@Param("code") String code);

    @Query("SELECT a FROM AccessCode a JOIN FETCH a.course c WHERE c.deletedAt IS NULL ORDER BY a.createdAt DESC")
    List<AccessCode> findAllByOrderByCreatedAtDesc();
}
