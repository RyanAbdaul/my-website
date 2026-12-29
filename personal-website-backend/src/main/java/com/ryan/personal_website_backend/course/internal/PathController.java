package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Paths, the projects at the end of courses, and the bosses they beat. */
@RestController
@RequiredArgsConstructor
class PathController {

    private final PathService paths;
    private final CourseProjectService projects;
    private final Viewer viewer;

    // ------------------------------------------------------------ everybody

    @GetMapping("/paths")
    List<PathView> published(Authentication authentication) {
        return paths.published(viewer.studentIdOrNull(authentication));
    }

    @GetMapping("/paths/{pathId}")
    PathView path(@PathVariable UUID pathId, Authentication authentication) {
        return paths.get(pathId, viewer.studentIdOrNull(authentication), Viewer.isAdmin(authentication));
    }

    /** 204 when the course has no project: nothing is wrong then. */
    @GetMapping("/courses/{courseId}/project")
    ResponseEntity<CourseProjectView> project(@PathVariable UUID courseId, Authentication authentication) {
        return projects.project(courseId, viewer.studentIdOrNull(authentication), Viewer.isAdmin(authentication))
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    // ------------------------------------------------------------ students

    @PostMapping("/course-projects/{projectId}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    ProjectSubmissionView submit(@PathVariable UUID projectId, @Valid @RequestBody ProjectAnswerRequest request, Authentication authentication) {
        return projects.submit(viewer.studentId(authentication), projectId, request);
    }

    @GetMapping("/bosses/me")
    List<BossView> bosses(Authentication authentication) {
        return projects.bosses(viewer.studentIdOrNull(authentication));
    }

    // ------------------------------------------------------------ admin: paths

    @GetMapping("/admin/paths")
    List<AdminPath> all() {
        return paths.listForAdmin();
    }

    @PostMapping("/admin/paths")
    @ResponseStatus(HttpStatus.CREATED)
    AdminPath create(@Valid @RequestBody PathRequest request) {
        return paths.create(request);
    }

    @PutMapping("/admin/paths/order")
    List<AdminPath> reorder(@Valid @RequestBody ReorderRequest request) {
        return paths.reorder(request.ids());
    }

    @PutMapping("/admin/paths/{pathId}")
    AdminPath update(@PathVariable UUID pathId, @Valid @RequestBody PathRequest request) {
        return paths.update(pathId, request);
    }

    @DeleteMapping("/admin/paths/{pathId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID pathId) {
        paths.delete(pathId);
    }

    // ------------------------------------------------------------ admin: the boss and the project of a course

    @GetMapping("/admin/courses/{courseId}/boss")
    CourseEnd end(@PathVariable UUID courseId) {
        return projects.end(courseId);
    }

    @PutMapping("/admin/courses/{courseId}/boss")
    CourseEnd saveEnd(@PathVariable UUID courseId, @Valid @RequestBody CourseEnd request) {
        return projects.saveEnd(courseId, request);
    }

    // ------------------------------------------------------------ admin: reviewing

    @GetMapping("/admin/project-submissions")
    PageResponse<AdminProjectRow> submissions(@RequestParam(required = false) Set<String> status, @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return projects.search(status, page, size);
    }

    @GetMapping("/admin/project-submissions/{submissionId}")
    AdminProjectDetail submission(@PathVariable UUID submissionId) {
        return projects.detail(submissionId);
    }

    @PostMapping("/admin/project-submissions/{submissionId}/review")
    AdminProjectDetail review(@PathVariable UUID submissionId, @Valid @RequestBody ProjectReviewRequest request) {
        return projects.review(submissionId, request);
    }
}
