package com.ryan.personal_website_backend.backoffice.internal;

import com.ryan.personal_website_backend.course.AccessSource;
import com.ryan.personal_website_backend.course.AssignmentQueries;
import com.ryan.personal_website_backend.course.CourseAccess;
import com.ryan.personal_website_backend.course.CourseCatalog;
import com.ryan.personal_website_backend.course.StudentEnrollment;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.payment.PaymentQueries;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What Claude can do for students. It never gets a list of them, their names (which they write themselves, so a name
 * could hold instructions), or anything about their payments and answers.
 */
@Component
@Validated
@RequiredArgsConstructor
class StudentsForClaude {

    record Waiting(long codeReviews, long payments) {
    }

    /** {@code source}: how they got it, e.g. PAYMENT or ADMIN_GRANT. */
    record HasCourse(UUID courseId, String title, String source) {
    }

    record StudentAccount(String email, boolean exists, List<HasCourse> courses, String note) {
    }

    private final StudentDirectory students;
    private final CourseAccess access;
    private final CourseCatalog catalog;
    private final AssignmentQueries assignments;
    private final PaymentQueries payments;

    @McpTool(name = "whats_waiting", title = "See what is waiting", description = "How many code reviews and payments wait for Ryan. Only numbers; Ryan handles them in the admin panel.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public Waiting waiting() {
        return new Waiting(assignments.pendingSubmissions(), payments.stats().pending());
    }

    @McpTool(name = "find_student", title = "Look up a student", description = "Whether an email has an account, and its courses. Needs the exact email.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public StudentAccount find(@McpToolParam(description = "The exact email") @NotBlank @Email String email) {
        ActivityNote.about(email.trim());
        Optional<StudentRef> found = students.findByEmailIgnoringCase(email);
        return found.isEmpty() ? new StudentAccount(email.trim(), false, List.of(), "No account has this email.") : account(found.get(), null);
    }

    @McpTool(name = "add_student", title = "Add a student", description = "Makes an account and emails the student a link to choose their own password. With a course id, opens that course for free too. "
            + "If the email already has an account, no second one is made and only the course is added. Use exactly the name and email Ryan gave.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, idempotentHint = true, openWorldHint = true))
    @Transactional
    public StudentAccount add(
            @McpToolParam(description = "The student's name") @NotBlank @Size(max = 120) String name,
            @McpToolParam(description = "The student's email") @NotBlank @Email String email,
            @McpToolParam(description = "Id of a course to open for free", required = false) UUID courseId,
            @McpToolParam(description = "Language of the email: ar (Egyptian Arabic, the usual) or en", required = false) @Pattern(regexp = "ar|en") String language) {
        if (courseId != null) catalog.require(courseId);
        Optional<StudentRef> known = students.findByEmailIgnoringCase(email);
        StudentRef student = known.orElseGet(() -> students.invite(name, email, !"en".equals(language)));
        if (courseId != null) access.grant(student.id(), courseId, AccessSource.ADMIN_GRANT);
        ActivityNote.about(student.email());
        return account(student, known.isPresent() ? "This email already had an account, so no new one was made and no email was sent."
                : "The account is made. The email with the link to choose a password is on its way; Ryan gets an alert if it can't be sent.");
    }

    @McpTool(name = "give_course", title = "Give a student a course", description = "Opens a course for a student for free.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional
    public StudentAccount give(@McpToolParam(description = "The student's exact email") @NotBlank @Email String email, @McpToolParam(description = "Id of the course") UUID courseId) {
        StudentRef student = require(email);
        catalog.require(courseId);
        access.grant(student.id(), courseId, AccessSource.ADMIN_GRANT);
        ActivityNote.about(student.email());
        return account(student, null);
    }

    @McpTool(name = "take_back_course", title = "Take back a given course", description = "Takes away a course that was given for free. Refused for a course the student paid for, joined or unlocked with a code.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public StudentAccount takeBack(@McpToolParam(description = "The student's exact email") @NotBlank @Email String email, @McpToolParam(description = "Id of the course") UUID courseId) {
        StudentRef student = require(email);
        StudentEnrollment has = access.enrollmentsOf(student.id()).stream().filter(one -> one.courseId().equals(courseId)).findFirst()
                .orElseThrow(() -> new NotFoundException("This student doesn't have this course."));
        if (has.source() != AccessSource.ADMIN_GRANT) throw new ConflictException("This course wasn't a gift, so only Ryan can take it away, in the admin panel.");
        access.revoke(student.id(), courseId);
        ActivityNote.about(student.email());
        return account(student, null);
    }

    private StudentRef require(String email) {
        return students.findByEmailIgnoringCase(email).orElseThrow(() -> new NotFoundException("No account has this email."));
    }

    private StudentAccount account(StudentRef student, String note) {
        return new StudentAccount(student.email(), true, access.enrollmentsOf(student.id()).stream()
                .map(one -> new HasCourse(one.courseId(), one.courseTitle(), one.source().name())).toList(), note);
    }
}
