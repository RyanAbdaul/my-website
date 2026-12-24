package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.ForbiddenException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ReviewService {

    private final ReviewRepo reviewRepo;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;
    private final StudentDirectory studentDirectory;

    List<ReviewResponse> forCourse(UUID courseId) {
        catalog.require(courseId, false);
        List<Review> reviews = reviewRepo.findByCourseIdOrderByCreateTimeDesc(courseId);
        Map<UUID, StudentRef> students = studentDirectory.findAllById(
                reviews.stream().map(Review::getStudentId).collect(Collectors.toSet()));
        return reviews.stream().map(review -> response(review, students.get(review.getStudentId()))).toList();
    }

    @Transactional
    ReviewResponse create(UUID studentId, ReviewRequest request) {
        if (!enrollments.hasAccess(studentId, request.courseId())) {
            throw new ForbiddenException("Only enrolled students can review this course.");
        }
        if (reviewRepo.existsByStudentIdAndCourseId(studentId, request.courseId())) {
            throw new ConflictException("You have already reviewed this course.");
        }
        Review review = new Review();
        review.setStudentId(studentId);
        review.setCourse(catalog.require(request.courseId(), true));
        ActivityNote.about(review.getCourse().getTitle() + ", " + request.rating() + " of 5");
        review.setRating(request.rating());
        review.setComment(request.comment() == null || request.comment().isBlank() ? null : request.comment().trim());
        return response(reviewRepo.save(review), studentDirectory.findById(studentId).orElse(null));
    }

    @Transactional
    void delete(UUID reviewId) {
        if (!reviewRepo.existsById(reviewId)) throw new NotFoundException("Review not found.");
        reviewRepo.deleteById(reviewId);
    }

    private static ReviewResponse response(Review review, StudentRef student) {
        return new ReviewResponse(review.getId(), student == null ? "Former student" : student.name(),
                review.getCourse().getId(), review.getRating(), review.getComment(),
                review.getCreateTime() == null ? null : review.getCreateTime().toInstant());
    }
}
