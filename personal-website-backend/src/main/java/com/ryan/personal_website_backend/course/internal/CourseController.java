package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Public catalog and course outline. */
@RestController
@RequiredArgsConstructor
class CourseController {

    private final CatalogService catalog;
    private final CurriculumService curriculum;
    private final EnrollmentService enrollments;
    private final Viewer viewer;

    @GetMapping("/courses")
    @RateLimit(RateLimitTier.RELAXED)
    List<CourseResponse> list(@RequestParam(required = false) String title,
                              @RequestParam(required = false) BigDecimal minPrice,
                              @RequestParam(required = false) BigDecimal maxPrice) {
        return catalog.listPublic(title, minPrice, maxPrice);
    }

    @GetMapping("/courses/featured")
    List<CourseResponse> featured() {
        return catalog.featured();
    }

    @GetMapping("/courses/{courseId}")
    CourseResponse get(@PathVariable UUID courseId, Authentication authentication) {
        return catalog.get(courseId, Viewer.isAdmin(authentication));
    }

    /**
     * The outline of a course. Video links are only included for lessons the viewer may watch
     * (enrolled students, the admin, and free-preview lessons for everyone).
     */
    @GetMapping({"/courses/{courseId}/curriculum", "/sections/course/{courseId}/content"})
    List<SectionView> curriculum(@PathVariable UUID courseId, Authentication authentication) {
        boolean admin = Viewer.isAdmin(authentication);
        UUID studentId = viewer.studentIdOrNull(authentication);
        boolean enrolled = admin || enrollments.hasAccess(studentId, courseId);
        return curriculum.outline(courseId, admin, lesson -> enrolled);
    }
}
