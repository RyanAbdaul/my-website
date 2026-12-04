package com.ryan.personal_website_backend.course.internal;

import org.springframework.data.jpa.repository.EntityGraph;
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

    @Query("SELECT l.course.id, COUNT(l), COALESCE(SUM(l.durationMinutes), 0) FROM Lesson l WHERE l.course.id IN :courseIds GROUP BY l.course.id")
    List<Object[]> statsByCourse(@Param("courseIds") Collection<UUID> courseIds);
}

interface EnrollmentRepo extends JpaRepository<Enrollment, UUID> {

    @EntityGraph(attributePaths = "course")
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(UUID studentId);

    List<Enrollment> findByCourseIdOrderByEnrolledAtDesc(UUID courseId);

    Optional<Enrollment> findByStudentIdAndCourseId(UUID studentId, UUID courseId);

    boolean existsByStudentIdAndCourseId(UUID studentId, UUID courseId);

    @Query("SELECT e.studentId, COUNT(e) FROM Enrollment e WHERE e.studentId IN :studentIds GROUP BY e.studentId")
    List<Object[]> countByStudent(@Param("studentIds") Collection<UUID> studentIds);

    @Query("SELECT e.course.id, COUNT(e) FROM Enrollment e GROUP BY e.course.id")
    List<Object[]> countByCourse();
}

interface ProgressRepo extends JpaRepository<Progress, UUID> {

    Optional<Progress> findByStudentIdAndLessonId(UUID studentId, UUID lessonId);

    @Query("SELECT p.lesson.id FROM Progress p WHERE p.studentId = :studentId AND p.lesson.course.id = :courseId AND p.isComplete = true")
    List<UUID> completedLessonIds(@Param("studentId") UUID studentId, @Param("courseId") UUID courseId);

    @Query("SELECT p.lesson.course.id, COUNT(p) FROM Progress p WHERE p.studentId = :studentId AND p.isComplete = true GROUP BY p.lesson.course.id")
    List<Object[]> completedCountByCourse(@Param("studentId") UUID studentId);
}

interface CourseProgressRepo extends JpaRepository<CourseProgress, UUID> {

    Optional<CourseProgress> findByStudentIdAndCourseId(UUID studentId, UUID courseId);
}

interface ReviewRepo extends JpaRepository<Review, UUID> {

    List<Review> findByCourseIdOrderByCreateTimeDesc(UUID courseId);

    boolean existsByStudentIdAndCourseId(UUID studentId, UUID courseId);
}

interface AccessCodeRepo extends JpaRepository<AccessCode, UUID> {

    @EntityGraph(attributePaths = "course")
    Optional<AccessCode> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    /** Row lock so two students cannot both take the last redemption. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccessCode a JOIN FETCH a.course WHERE UPPER(a.code) = UPPER(:code)")
    Optional<AccessCode> lockByCode(@Param("code") String code);

    @EntityGraph(attributePaths = "course")
    List<AccessCode> findAllByOrderByCreatedAtDesc();
}
