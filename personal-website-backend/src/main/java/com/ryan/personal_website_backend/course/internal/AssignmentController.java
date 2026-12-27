package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class AssignmentController {

    private final AssignmentService assignments;
    private final Viewer viewer;
    private final CodeRunner runner;

    // ------------------------------------------------------------ students

    @GetMapping("/lessons/{lessonId}/extras")
    LessonExtras extras(@PathVariable UUID lessonId, Authentication authentication) {
        return assignments.extras(lessonId, viewer.studentIdOrNull(authentication), Viewer.isAdmin(authentication));
    }

    @GetMapping("/lessons/{lessonId}/resources/{resourceId}/file")
    ResponseEntity<Resource> download(@PathVariable UUID lessonId, @PathVariable UUID resourceId, Authentication authentication) {
        Resource file = assignments.resourceFile(lessonId, resourceId, viewer.studentIdOrNull(authentication), Viewer.isAdmin(authentication));
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(assignments.resourceFileName(resourceId), StandardCharsets.UTF_8).build().toString())
                .body(file);
    }

    @PostMapping("/assignments/{assignmentId}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    SubmissionView submit(@PathVariable UUID assignmentId, @Valid @RequestBody SubmitRequest request, Authentication authentication) {
        return assignments.submit(viewer.studentId(authentication), assignmentId, request);
    }

    @GetMapping("/assignments/board")
    List<BoardCourse> board(Authentication authentication) {
        return assignments.board(viewer.studentId(authentication));
    }

    @GetMapping("/assignments/me")
    List<MyAssignmentRow> mine(Authentication authentication) {
        return assignments.mine(viewer.studentId(authentication));
    }

    // ------------------------------------------------------------ admin: authoring

    @GetMapping("/admin/lessons/{lessonId}/extras")
    AdminLessonExtras adminExtras(@PathVariable UUID lessonId) {
        return assignments.adminExtras(lessonId);
    }

    @PostMapping("/admin/lessons/{lessonId}/resources")
    AdminLessonExtras addLink(@PathVariable UUID lessonId, @Valid @RequestBody ResourceLinkRequest request) {
        return assignments.addLink(lessonId, request);
    }

    @PostMapping(path = "/admin/lessons/{lessonId}/resources/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    AdminLessonExtras addFile(@PathVariable UUID lessonId, @RequestParam(required = false) String title,
                              @RequestParam("file") MultipartFile file) {
        return assignments.addFile(lessonId, title, file);
    }

    @DeleteMapping("/admin/resources/{resourceId}")
    AdminLessonExtras deleteResource(@PathVariable UUID resourceId) {
        return assignments.deleteResource(resourceId);
    }

    @PostMapping("/admin/lessons/{lessonId}/assignments")
    AdminLessonExtras createAssignment(@PathVariable UUID lessonId, @Valid @RequestBody AssignmentRequest request) {
        return assignments.createAssignment(lessonId, request);
    }

    @PutMapping("/admin/assignments/{assignmentId}")
    AdminLessonExtras updateAssignment(@PathVariable UUID assignmentId, @Valid @RequestBody AssignmentRequest request) {
        return assignments.updateAssignment(assignmentId, request);
    }

    @DeleteMapping("/admin/assignments/{assignmentId}")
    AdminLessonExtras deleteAssignment(@PathVariable UUID assignmentId) {
        return assignments.deleteAssignment(assignmentId);
    }

    /** Waits for the result: the admin is looking at it. */
    @PostMapping("/admin/assignments/try-checks")
    JsonNode tryChecks(@Valid @RequestBody TryChecksRequest request) {
        try {
            return runner.check(request.language(), request.solution(), request.solution(), request.checks());
        } catch (IOException e) {
            throw new ConflictException("The code runner isn't answering, so nothing could be run.");
        }
    }

    // ------------------------------------------------------------ admin: reviewing

    @GetMapping("/admin/submissions")
    PageResponse<AdminSubmissionRow> submissions(@RequestParam(required = false) Set<String> status,
                                                 @RequestParam(required = false) Set<String> check,
                                                 @RequestParam(required = false) UUID courseId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return assignments.searchSubmissions(status, check, courseId, page, size);
    }

    @GetMapping("/admin/submissions/{submissionId}")
    AdminSubmissionDetail submission(@PathVariable UUID submissionId) {
        return assignments.submission(submissionId);
    }

    @PostMapping("/admin/submissions/{submissionId}/check")
    AdminSubmissionDetail checkAgain(@PathVariable UUID submissionId) {
        return assignments.checkAgain(submissionId);
    }

    @PostMapping("/admin/submissions/{submissionId}/review")
    AdminSubmissionDetail review(@PathVariable UUID submissionId, @Valid @RequestBody SubmissionReviewRequest request) {
        return assignments.review(submissionId, request);
    }
}
