package com.ryan.personal_website_backend.course.internal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Admin course building. Every curriculum change returns the full, updated curriculum so the
 * admin UI can simply re-render after each action.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
class AdminCourseController {

    private final CatalogService catalog;
    private final CurriculumService curriculum;
    private final EnrollmentService enrollments;
    private final ReviewService reviews;
    private final AccessCodeService accessCodes;

    // ------------------------------------------------------------ courses

    @GetMapping("/courses")
    List<AdminCourseRow> courses() {
        return catalog.listForAdmin();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    CourseResponse createCourse(@Valid @RequestBody CourseRequest request) {
        return catalog.create(request);
    }

    @PutMapping("/courses/{courseId}")
    CourseResponse updateCourse(@PathVariable UUID courseId, @Valid @RequestBody CourseRequest request) {
        return catalog.update(courseId, request);
    }

    @DeleteMapping("/courses/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCourse(@PathVariable UUID courseId) {
        catalog.delete(courseId);
    }

    @GetMapping("/courses/{courseId}/enrollments")
    List<CourseEnrollmentRow> enrollments(@PathVariable UUID courseId) {
        return enrollments.enrollmentsOfCourse(courseId);
    }

    // ------------------------------------------------------------ curriculum

    @GetMapping("/courses/{courseId}/curriculum")
    CurriculumResponse curriculum(@PathVariable UUID courseId) {
        return curriculum.adminCurriculum(courseId);
    }

    @PutMapping("/courses/{courseId}/lesson-lengths")
    CurriculumResponse setLengths(@PathVariable UUID courseId, @Valid @RequestBody LessonLengths lengths) {
        return curriculum.setLengths(courseId, lengths);
    }

    @PostMapping("/courses/{courseId}/sections")
    CurriculumResponse createSection(@PathVariable UUID courseId, @Valid @RequestBody SectionRequest request) {
        return curriculum.createSection(courseId, request);
    }

    @PutMapping("/courses/{courseId}/sections/order")
    CurriculumResponse reorderSections(@PathVariable UUID courseId, @Valid @RequestBody ReorderRequest request) {
        return curriculum.reorderSections(courseId, request.ids());
    }

    @PutMapping("/sections/{sectionId}")
    CurriculumResponse updateSection(@PathVariable UUID sectionId, @Valid @RequestBody SectionRequest request) {
        return curriculum.updateSection(sectionId, request);
    }

    @DeleteMapping("/sections/{sectionId}")
    CurriculumResponse deleteSection(@PathVariable UUID sectionId) {
        return curriculum.deleteSection(sectionId);
    }

    @PostMapping("/sections/{sectionId}/units")
    CurriculumResponse createUnit(@PathVariable UUID sectionId, @Valid @RequestBody UnitRequest request) {
        return curriculum.createUnit(sectionId, request);
    }

    @PutMapping("/sections/{sectionId}/units/order")
    CurriculumResponse reorderUnits(@PathVariable UUID sectionId, @Valid @RequestBody ReorderRequest request) {
        return curriculum.reorderUnits(sectionId, request.ids());
    }

    @PutMapping("/units/{unitId}")
    CurriculumResponse updateUnit(@PathVariable UUID unitId, @Valid @RequestBody UnitRequest request) {
        return curriculum.updateUnit(unitId, request);
    }

    @DeleteMapping("/units/{unitId}")
    CurriculumResponse deleteUnit(@PathVariable UUID unitId) {
        return curriculum.deleteUnit(unitId);
    }

    @PutMapping("/units/{unitId}/move")
    CurriculumResponse moveUnit(@PathVariable UUID unitId, @Valid @RequestBody MoveRequest request) {
        return curriculum.moveUnit(unitId, request);
    }

    @PostMapping("/units/{unitId}/lessons")
    CurriculumResponse createLesson(@PathVariable UUID unitId, @Valid @RequestBody LessonRequest request) {
        return curriculum.createLessons(unitId, List.of(request));
    }

    /** Add many videos at once (e.g. a pasted list of links). */
    @PostMapping("/units/{unitId}/lessons/bulk")
    CurriculumResponse createLessons(@PathVariable UUID unitId, @Valid @RequestBody BulkLessonsRequest request) {
        return curriculum.createLessons(unitId, request.lessons());
    }

    @PutMapping("/units/{unitId}/lessons/order")
    CurriculumResponse reorderLessons(@PathVariable UUID unitId, @Valid @RequestBody ReorderRequest request) {
        return curriculum.reorderLessons(unitId, request.ids());
    }

    @PutMapping("/lessons/{lessonId}")
    CurriculumResponse updateLesson(@PathVariable UUID lessonId, @Valid @RequestBody LessonRequest request) {
        return curriculum.updateLesson(lessonId, request);
    }

    @DeleteMapping("/lessons/{lessonId}")
    CurriculumResponse deleteLesson(@PathVariable UUID lessonId) {
        return curriculum.deleteLesson(lessonId);
    }

    @PutMapping("/lessons/{lessonId}/move")
    CurriculumResponse moveLesson(@PathVariable UUID lessonId, @Valid @RequestBody MoveRequest request) {
        return curriculum.moveLesson(lessonId, request);
    }

    // ------------------------------------------------------------ reviews & access codes

    @DeleteMapping("/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteReview(@PathVariable UUID reviewId) {
        reviews.delete(reviewId);
    }

    @GetMapping("/access-codes")
    List<AccessCodeResponse> accessCodes() {
        return accessCodes.list();
    }

    @PostMapping("/access-codes")
    @ResponseStatus(HttpStatus.CREATED)
    AccessCodeResponse createAccessCode(@Valid @RequestBody AccessCodeRequest request) {
        return accessCodes.create(request);
    }

    @PostMapping("/access-codes/{id}/deactivate")
    AccessCodeResponse deactivate(@PathVariable UUID id) {
        return accessCodes.setActive(id, false);
    }

    @PostMapping("/access-codes/{id}/activate")
    AccessCodeResponse activate(@PathVariable UUID id) {
        return accessCodes.setActive(id, true);
    }

    @DeleteMapping("/access-codes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteAccessCode(@PathVariable UUID id) {
        accessCodes.delete(id);
    }
}
