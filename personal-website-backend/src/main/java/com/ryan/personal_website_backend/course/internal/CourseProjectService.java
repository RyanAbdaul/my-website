package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.ProjectReviewed;
import com.ryan.personal_website_backend.course.ProjectSubmitted;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.ForbiddenException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The project at the end of a course: send it, have it reviewed, and beat the boss. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CourseProjectService {

    private static final AssignmentSubmission.Status PENDING = AssignmentSubmission.Status.PENDING;
    private static final AssignmentSubmission.Status APPROVED = AssignmentSubmission.Status.APPROVED;

    private final CourseProjectRepo projects;
    private final ProjectSubmissionRepo submissions;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;
    private final StudentDirectory studentDirectory;
    private final ApplicationEventPublisher events;

    // ------------------------------------------------------------ for students

    /** Empty when the course has no project. Everybody may know which boss waits; what to build is for those who have the course. */
    Optional<CourseProjectView> project(UUID courseId, UUID studentId, boolean admin) {
        Course course = catalog.require(courseId, admin);
        boolean enrolled = enrollments.hasAccess(studentId, courseId);
        return projects.findByCourseId(courseId).map(project -> {
            List<ProjectSubmission> mine = studentId == null ? List.of()
                    : submissions.findByStudentIdAndProjectIdOrderBySubmittedAtDesc(studentId, project.getId());
            // A win may have no boss of its own: the site picked one then, and it stays that one when the admin chooses another later.
            Optional<ProjectSubmission> win = mine.stream().filter(s -> s.getStatus() == APPROVED).findFirst();
            String boss = win.isPresent() ? win.get().getBeatenBoss() : course.getBoss();
            return new CourseProjectView(project.getId(), courseId, course.getTitle(), project.getTitle(),
                    enrolled || admin ? project.getInstructions() : null, boss, course.getMapScene(), enrolled,
                    mine.stream().map(CourseProjectService::view).toList());
        });
    }

    @Transactional
    ProjectSubmissionView submit(UUID studentId, UUID projectId, ProjectAnswerRequest request) {
        CourseProject project = projects.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found."));
        Course course = catalog.require(project.getCourse().getId(), false);
        if (!enrollments.hasAccess(studentId, course.getId())) throw new ForbiddenException("Enroll in the course to send its project.");
        if (submissions.existsByStudentIdAndProjectIdAndStatus(studentId, projectId, APPROVED)) throw new ConflictException("You have already beaten this boss.");
        if (submissions.existsByStudentIdAndProjectIdAndStatus(studentId, projectId, PENDING)) {
            throw new ConflictException("Your project is still waiting for review. You can send it again after you get feedback.");
        }
        ActivityNote.about(project.getTitle() + ", " + course.getTitle());
        ProjectSubmission submission = new ProjectSubmission();
        submission.setProject(project);
        submission.setStudentId(studentId);
        submission.setRepoUrl(request.repoUrl().trim());
        submission.setLiveUrl(blankToNull(request.liveUrl()));
        submission.setStudentNote(blankToNull(request.note()));
        submissions.save(submission);
        StudentRef student = studentDirectory.require(studentId);
        events.publishEvent(new ProjectSubmitted(submission.getId(), student.name(), project.getTitle(), course.getTitle()));
        return view(submission);
    }

    /** Every boss that stands in a course on the site, and the ones the student has beaten, wherever their course is now. */
    List<BossView> bosses(UUID studentId) {
        Map<UUID, ProjectSubmission> wins = winsByCourse(studentId);
        List<BossView> found = new ArrayList<>(wins.values().stream()
                .map(win -> new BossView(win.getBeatenBoss(), win.getProject().getCourse().getId(), win.getProject().getCourse().getTitle(), win.getReviewedAt())).toList());
        projects.findAllLive().stream().map(CourseProject::getCourse)
                .filter(course -> course.getStatus().listed() && !wins.containsKey(course.getId()))
                .sorted(Comparator.comparing(Course::getTitle))
                .forEach(course -> found.add(new BossView(course.getBoss(), course.getId(), course.getTitle(), null)));
        return found;
    }

    /** The approved project of each course. Nothing for somebody who isn't signed in. */
    Map<UUID, ProjectSubmission> winsByCourse(UUID studentId) {
        if (studentId == null) return Map.of();
        return submissions.wins(studentId).stream().collect(Collectors.toMap(win -> win.getProject().getCourse().getId(), Function.identity(),
                (first, second) -> first, java.util.LinkedHashMap::new));
    }

    // ------------------------------------------------------------ for the admin: the end of a course

    CourseEnd end(UUID courseId) {
        Course course = catalog.require(courseId, true);
        ProjectText project = projects.findByCourseId(courseId).map(p -> new ProjectText(p.getTitle(), p.getInstructions())).orElse(null);
        return new CourseEnd(course.getBoss(), course.getMapScene(), project);
    }

    @Transactional
    CourseEnd saveEnd(UUID courseId, CourseEnd request) {
        Course course = catalog.require(courseId, true);
        course.setBoss(request.boss());
        course.setMapScene(request.scene());
        ActivityNote.about(course.getTitle());
        Optional<CourseProject> existing = projects.findByCourseId(courseId);
        if (request.project() == null) existing.ifPresent(this::remove);
        else {
            CourseProject project = existing.orElseGet(CourseProject::new);
            if (existing.isEmpty()) project.setCourse(course);
            project.setTitle(request.project().title().trim());
            project.setInstructions(request.project().instructions().trim());
            projects.saveAndFlush(project);
        }
        return end(courseId);
    }

    /** Deleting it would take the beaten boss away from every student who sent it. */
    private void remove(CourseProject project) {
        if (submissions.existsByProjectId(project.getId())) {
            throw new ConflictException("Students have already sent this project, so it can't be removed. You can still change it.");
        }
        projects.delete(project);
        projects.flush();
    }

    // ------------------------------------------------------------ for the admin: reviewing

    PageResponse<AdminProjectRow> search(Set<String> statuses, int page, int size) {
        Set<AssignmentSubmission.Status> filter = statuses == null || statuses.isEmpty() ? EnumSet.allOf(AssignmentSubmission.Status.class)
                : statuses.stream().map(AssignmentSubmission.Status::valueOf).collect(Collectors.toSet());
        // Oldest first while waiting (fair queue), newest first otherwise.
        Sort sort = Sort.by(filter.equals(EnumSet.of(PENDING)) ? Sort.Direction.ASC : Sort.Direction.DESC, "submittedAt");
        var result = submissions.search(filter, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort));
        Map<UUID, StudentRef> students = studentDirectory.findAllById(result.getContent().stream().map(ProjectSubmission::getStudentId).collect(Collectors.toSet()));
        return PageResponse.of(result, s -> row(s, students.get(s.getStudentId())));
    }

    AdminProjectDetail detail(UUID submissionId) {
        ProjectSubmission s = live(submissionId);
        List<ProjectSubmissionView> others = attempts(s).stream().filter(other -> !other.getId().equals(s.getId())).map(CourseProjectService::view).toList();
        return new AdminProjectDetail(row(s, studentDirectory.findById(s.getStudentId()).orElse(null)), s.getRepoUrl(), s.getLiveUrl(),
                s.getStudentNote(), s.getFeedback(), s.getProject().getInstructions(), others);
    }

    /** Approving it is the blow that ends the boss. A decision can be changed later, like that about an assignment. */
    @Transactional
    AdminProjectDetail review(UUID submissionId, ProjectReviewRequest request) {
        ProjectSubmission s = live(submissionId);
        var status = AssignmentSubmission.Status.valueOf(request.status());
        boolean news = status != s.getStatus();
        CourseProject project = s.getProject();
        if (news) {
            s.setStatus(status);
            s.setBeatenBoss(status == APPROVED ? project.getCourse().getBoss() : null);
            s.setReviewedAt(Instant.now());
            events.publishEvent(new ProjectReviewed(s.getStudentId(), project.getCourse().getId(), project.getTitle(), status == APPROVED));
        }
        s.setFeedback(request.feedback().trim());
        ActivityNote.about(project.getTitle());
        return detail(submissionId);
    }

    // ------------------------------------------------------------ helpers

    private ProjectSubmission live(UUID submissionId) {
        return submissions.findLive(submissionId).orElseThrow(() -> new NotFoundException("Submission not found."));
    }

    /** Of the same student at the same project, newest first. */
    private List<ProjectSubmission> attempts(ProjectSubmission s) {
        return submissions.findByStudentIdAndProjectIdOrderBySubmittedAtDesc(s.getStudentId(), s.getProject().getId());
    }

    private AdminProjectRow row(ProjectSubmission s, StudentRef student) {
        CourseProject project = s.getProject();
        Course course = project.getCourse();
        int attempt = (int) attempts(s).stream().filter(other -> !other.getSubmittedAt().isAfter(s.getSubmittedAt())).count();
        return new AdminProjectRow(s.getId(), s.getStatus().name(), s.getSubmittedAt(), s.getReviewedAt(), s.getSubmittedAt().plus(AssignmentService.FEEDBACK_WITHIN),
                s.getStudentId(), student == null ? "Deleted student" : student.name(), student == null ? null : student.email(),
                course.getId(), course.getTitle(), project.getTitle(), course.getBoss(), attempt);
    }

    private static ProjectSubmissionView view(ProjectSubmission s) {
        return new ProjectSubmissionView(s.getId(), s.getRepoUrl(), s.getLiveUrl(), s.getStudentNote(), s.getStatus().name(), s.getFeedback(),
                s.getSubmittedAt(), s.getReviewedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
