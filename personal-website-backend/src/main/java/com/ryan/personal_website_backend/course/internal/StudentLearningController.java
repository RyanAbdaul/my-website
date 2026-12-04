package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Everything a signed-in student does with their own courses. The student is always taken from the token. */
@RestController
@RequiredArgsConstructor
class StudentLearningController {

    private final EnrollmentService enrollments;
    private final LearningService learning;
    private final ReviewService reviews;
    private final AccessCodeService accessCodes;
    private final Viewer viewer;

    @GetMapping("/enrollments/me")
    List<MyCourseResponse> myCourses(Authentication authentication) {
        return enrollments.myCourses(viewer.studentId(authentication));
    }

    @GetMapping("/enrollments/courses/{courseId}/me")
    boolean isEnrolled(@PathVariable UUID courseId, Authentication authentication) {
        return Viewer.isAdmin(authentication)
                || enrollments.hasAccess(viewer.studentId(authentication), courseId);
    }

    @PostMapping("/enrollments/courses/{courseId}/me")
    @ResponseStatus(HttpStatus.CREATED)
    void enrollInFreeCourse(@PathVariable UUID courseId, Authentication authentication) {
        enrollments.enrollInFreeCourse(viewer.studentId(authentication), courseId);
    }

    @PostMapping("/access-codes/redeem")
    @RateLimit(RateLimitTier.STRICT)
    RedeemResponse redeem(@Valid @RequestBody RedeemRequest request, Authentication authentication) {
        return accessCodes.redeem(viewer.studentId(authentication), request.code());
    }

    @GetMapping("/progress/course/{courseId}/me")
    CourseProgressResponse progress(@PathVariable UUID courseId, Authentication authentication) {
        return learning.progress(viewer.studentId(authentication), courseId);
    }

    @PutMapping("/progress/lesson/{lessonId}/me")
    CourseProgressResponse setCompletion(@PathVariable UUID lessonId, @Valid @RequestBody ProgressUpdate update,
                                         Authentication authentication) {
        return learning.setCompletion(viewer.studentId(authentication), lessonId, update.isComplete());
    }

    @PutMapping("/progress/course/{courseId}/last-lesson")
    CourseProgressResponse setLastLesson(@PathVariable UUID courseId, @Valid @RequestBody LastLessonRequest request,
                                         Authentication authentication) {
        return learning.setLastLesson(viewer.studentId(authentication), courseId, request.lessonId());
    }

    @GetMapping({"/reviews/course/{courseId}", "/courses/{courseId}/reviews"})
    List<ReviewResponse> reviews(@PathVariable UUID courseId) {
        return reviews.forCourse(courseId);
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    ReviewResponse review(@Valid @RequestBody ReviewRequest request, Authentication authentication) {
        return reviews.create(viewer.studentId(authentication), request);
    }
}
