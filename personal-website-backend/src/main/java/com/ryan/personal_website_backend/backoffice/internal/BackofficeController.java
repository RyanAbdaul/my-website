package com.ryan.personal_website_backend.backoffice.internal;

import com.ryan.personal_website_backend.course.AccessSource;
import com.ryan.personal_website_backend.course.AssignmentQueries;
import com.ryan.personal_website_backend.course.CourseAccess;
import com.ryan.personal_website_backend.course.CourseCatalog;
import com.ryan.personal_website_backend.course.StudentEnrollment;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.payment.PaymentQueries;
import com.ryan.personal_website_backend.payment.PaymentStats;
import com.ryan.personal_website_backend.payment.PaymentView;
import com.ryan.personal_website_backend.shared.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

record StudentRow(UUID id, String name, String email, Instant joinedAt, boolean admin, long enrollmentCount) {
}

record StudentDetail(StudentRef student, List<StudentEnrollment> enrollments, List<PaymentView> payments) {
}

record CreateStudentRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String password
) {
}

record GrantAccessRequest(@NotNull UUID courseId) {
}

record DashboardResponse(long students, long newStudentsLast7Days, long enrollments, long courses,
                         PaymentStats payments, long pendingSubmissions) {
}

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
class BackofficeController {

    private final StudentDirectory students;
    private final CourseAccess courseAccess;
    private final CourseCatalog catalog;
    private final PaymentQueries payments;
    private final AssignmentQueries assignments;

    @GetMapping("/dashboard")
    DashboardResponse dashboard() {
        return new DashboardResponse(
                students.count(),
                students.countJoinedSince(Instant.now().minus(Duration.ofDays(7))),
                courseAccess.totalEnrollments(),
                catalog.all().size(),
                payments.stats(),
                assignments.pendingSubmissions());
    }

    /** Search by name or email; blank lists everyone, newest first. */
    @GetMapping("/students")
    PageResponse<StudentRow> search(@RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "25") int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        var result = students.search(q, pageable);
        Map<UUID, Long> counts = courseAccess.enrollmentCounts(result.map(StudentRef::id).getContent());
        return PageResponse.of(result, s -> new StudentRow(s.id(), s.name(), s.email(), s.joinedAt(), s.admin(),
                counts.getOrDefault(s.id(), 0L)));
    }

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    StudentRef create(@Valid @RequestBody CreateStudentRequest request) {
        return students.register(request.name(), request.email(), request.password());
    }

    @GetMapping("/students/{studentId}")
    StudentDetail detail(@PathVariable UUID studentId) {
        return new StudentDetail(students.require(studentId), courseAccess.enrollmentsOf(studentId),
                payments.forStudent(studentId));
    }

    @DeleteMapping("/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID studentId) {
        students.delete(studentId);
    }

    /** Give a student free access to a course (gift, scholarship, support case). */
    @PostMapping("/students/{studentId}/courses")
    @Transactional
    StudentDetail grant(@PathVariable UUID studentId, @Valid @RequestBody GrantAccessRequest request) {
        courseAccess.grant(studentId, request.courseId(), AccessSource.ADMIN_GRANT);
        return detail(studentId);
    }

    @DeleteMapping("/students/{studentId}/courses/{courseId}")
    @Transactional
    StudentDetail revoke(@PathVariable UUID studentId, @PathVariable UUID courseId) {
        courseAccess.revoke(studentId, courseId);
        return detail(studentId);
    }
}
