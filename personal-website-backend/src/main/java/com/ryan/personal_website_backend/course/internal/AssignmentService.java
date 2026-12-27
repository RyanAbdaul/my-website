package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.AssignmentQueries;
import com.ryan.personal_website_backend.course.AssignmentReviewed;
import com.ryan.personal_website_backend.course.AssignmentSubmitted;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.FileStorage;
import com.ryan.personal_website_backend.shared.ForbiddenException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Lesson resources, assignments, and the submit → review loop. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class AssignmentService implements AssignmentQueries {

    /** What we promise students. */
    static final Duration FEEDBACK_WITHIN = Duration.ofDays(3);

    private final LessonResourceRepo resourceRepo;
    private final AssignmentRepo assignmentRepo;
    private final AssignmentSubmissionRepo submissionRepo;
    private final CurriculumService curriculum;
    private final EnrollmentService enrollments;
    private final StudentDirectory studentDirectory;
    private final FileStorage fileStorage;
    private final ApplicationEventPublisher events;

    // ------------------------------------------------------------ students

    /** Resources and assignments of a lesson. Requires access to the course (free lessons are readable). */
    LessonExtras extras(UUID lessonId, UUID studentId, boolean admin) {
        Lesson lesson = admin ? curriculum.lesson(lessonId) : curriculum.publishedLesson(lessonId);
        boolean enrolled = admin || enrollments.hasAccess(studentId, lesson.getCourse().getId());
        if (!enrolled && !curriculum.isFree(lesson)) throw new ForbiddenException("You are not enrolled in this course.");

        List<Assignment> assignments = assignmentRepo.findByLessonIdOrderByOrderIndexAsc(lessonId);
        Map<UUID, List<AssignmentSubmission>> mine = studentId == null || assignments.isEmpty() ? Map.of()
                : submissionRepo.findByStudentIdAndAssignmentIdInOrderBySubmittedAtDesc(studentId,
                        assignments.stream().map(Assignment::getId).toList())
                .stream().collect(Collectors.groupingBy(s -> s.getAssignment().getId()));

        List<AssignmentView> views = assignments.stream().map(a -> {
            List<AssignmentSubmission> attempts = mine.getOrDefault(a.getId(), List.of());
            boolean reviewed = attempts.stream().anyMatch(s -> s.getStatus() != AssignmentSubmission.Status.PENDING);
            return new AssignmentView(a.getId(), lessonId, a.getTitle(), a.level().name(), a.getInstructions(),
                    a.getExamples().stream().map(e -> new ExampleView(e.input(), e.output(), e.explanation())).toList(), a.getLanguage(),
                    a.getStarterCode(), reviewed ? a.getSolution() : null, reviewed ? a.getSolutionExplanation() : null,
                    attempts.stream().map(AssignmentService::view).toList());
        }).toList();
        return new LessonExtras(lessonId, lesson.getTitle(), lesson.getCourse().getId(), lesson.getCourse().getTitle(),
                resources(lessonId), views, enrolled && studentId != null);
    }

    Resource resourceFile(UUID lessonId, UUID resourceId, UUID studentId, boolean admin) {
        LessonResource resource = resource(resourceId);
        if (!resource.getLesson().getId().equals(lessonId) || resource.getFileKey() == null) {
            throw new NotFoundException("File not found.");
        }
        extras(lessonId, studentId, admin); // access check
        return fileStorage.loadPrivate(resource.getFileKey());
    }

    String resourceFileName(UUID resourceId) {
        return resource(resourceId).getFileName();
    }

    @Transactional
    SubmissionView submit(UUID studentId, UUID assignmentId, SubmitRequest request) {
        Assignment assignment = assignment(assignmentId);
        Lesson lesson = curriculum.publishedLesson(assignment.getLesson().getId());
        if (!enrollments.hasAccess(studentId, lesson.getCourse().getId())) {
            throw new ForbiddenException("Enroll in the course to submit assignments.");
        }
        if (submissionRepo.existsByStudentIdAndAssignmentIdAndStatus(studentId, assignmentId, AssignmentSubmission.Status.PENDING)) {
            throw new ConflictException("Your last answer is still waiting for review. You can submit again after you get feedback.");
        }
        ActivityNote.about(assignment.getTitle() + ", " + lesson.getCourse().getTitle());
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setAssignment(assignment);
        submission.setStudentId(studentId);
        submission.setCode(request.code());
        submission.setStudentNote(blankToNull(request.note()));
        submission.askForCheck();
        events.publishEvent(new SubmissionChecker.CheckAsked());
        submissionRepo.save(submission);

        StudentRef student = studentDirectory.require(studentId);
        events.publishEvent(new AssignmentSubmitted(submission.getId(), student.name(), assignment.getTitle(),
                lesson.getCourse().getTitle()));
        return view(submission);
    }

    /** Every assignment of the courses the student has, newest course first. Classes and courses without any are left out. */
    List<BoardCourse> board(UUID studentId) {
        Map<UUID, List<String>> statuses = new HashMap<>();
        for (Object[] row : submissionRepo.statuses(studentId)) {
            statuses.computeIfAbsent((UUID) row[0], id -> new ArrayList<>()).add(((AssignmentSubmission.Status) row[1]).name());
        }
        return enrollments.coursesOf(studentId).stream().map(course -> {
            List<Lesson> lessons = curriculum.publishedLessons(course.getId());
            Map<UUID, List<BoardAssignment>> byLesson = new HashMap<>();
            for (Assignment a : assignmentRepo.findByLessonIdInOrderByOrderIndexAsc(lessons.stream().map(Lesson::getId).toList())) {
                byLesson.computeIfAbsent(a.getLesson().getId(), id -> new ArrayList<>()).add(new BoardAssignment(a.getId(),
                        a.getTitle(), a.level().name(), a.getLanguage(), statuses.getOrDefault(a.getId(), List.of())));
            }
            return new BoardCourse(course.getId(), course.getTitle(), course.getThumbnailLink(),
                    lessons.stream().filter(lesson -> byLesson.containsKey(lesson.getId())).map(lesson -> new BoardClass(
                            lesson.getId(), lesson.getTitle(), lesson.getUnit().getSection().getTitle(), byLesson.get(lesson.getId()))).toList());
        }).filter(course -> !course.classes().isEmpty()).toList();
    }

    /** Latest attempt per assignment, newest first. */
    List<MyAssignmentRow> mine(UUID studentId) {
        Map<UUID, List<AssignmentSubmission>> byAssignment = new LinkedHashMap<>();
        for (AssignmentSubmission s : submissionRepo.findByStudentIdOrderBySubmittedAtDesc(studentId)) {
            byAssignment.computeIfAbsent(s.getAssignment().getId(), id -> new ArrayList<>()).add(s);
        }
        return byAssignment.values().stream().map(attempts -> {
            AssignmentSubmission latest = attempts.getFirst();
            Assignment a = latest.getAssignment();
            Lesson lesson = a.getLesson();
            return new MyAssignmentRow(a.getId(), a.getTitle(), lesson.getId(), lesson.getTitle(),
                    lesson.getCourse().getId(), lesson.getCourse().getTitle(), attempts.size(), view(latest));
        }).toList();
    }

    // ------------------------------------------------------------ admin: authoring

    AdminLessonExtras adminExtras(UUID lessonId) {
        Lesson lesson = curriculum.lesson(lessonId);
        List<AdminAssignment> assignments = assignmentRepo.findByLessonIdOrderByOrderIndexAsc(lessonId).stream()
                .map(this::adminView).toList();
        return new AdminLessonExtras(lessonId, lesson.getTitle(), resources(lessonId), assignments);
    }

    @Transactional
    AdminLessonExtras addLink(UUID lessonId, ResourceLinkRequest request) {
        LessonResource resource = newResource(lessonId, request.title());
        resource.setUrl(request.url().trim());
        resourceRepo.save(resource);
        return adminExtras(lessonId);
    }

    @Transactional
    AdminLessonExtras addFile(UUID lessonId, String title, MultipartFile file) {
        FileStorage.StoredDocument stored = fileStorage.storeDocument(file, "lesson-resources");
        LessonResource resource = newResource(lessonId, title == null || title.isBlank() ? stored.fileName() : title);
        resource.setFileKey(stored.key());
        resource.setFileName(stored.fileName());
        resource.setFileSize(stored.size());
        resourceRepo.save(resource);
        return adminExtras(lessonId);
    }

    @Transactional
    AdminLessonExtras deleteResource(UUID resourceId) {
        LessonResource resource = resource(resourceId);
        UUID lessonId = resource.getLesson().getId();
        resourceRepo.delete(resource);
        if (resource.getFileKey() != null) fileStorage.deletePrivate(resource.getFileKey());
        resourceRepo.flush();
        Positioned.normalize(resourceRepo.findByLessonIdOrderByOrderIndexAsc(lessonId));
        return adminExtras(lessonId);
    }

    @Transactional
    AdminLessonExtras createAssignment(UUID lessonId, AssignmentRequest request) {
        Assignment assignment = new Assignment();
        assignment.setLesson(curriculum.lesson(lessonId));
        apply(assignment, request);
        Positioned.insertAt(assignmentRepo.findByLessonIdOrderByOrderIndexAsc(lessonId), assignment, null);
        assignmentRepo.save(assignment);
        return adminExtras(lessonId);
    }

    @Transactional
    AdminLessonExtras updateAssignment(UUID assignmentId, AssignmentRequest request) {
        Assignment assignment = assignment(assignmentId);
        apply(assignment, request);
        return adminExtras(assignment.getLesson().getId());
    }

    /** Also deletes its submissions. */
    @Transactional
    AdminLessonExtras deleteAssignment(UUID assignmentId) {
        Assignment assignment = assignment(assignmentId);
        UUID lessonId = assignment.getLesson().getId();
        assignmentRepo.delete(assignment);
        assignmentRepo.flush();
        Positioned.normalize(assignmentRepo.findByLessonIdOrderByOrderIndexAsc(lessonId));
        return adminExtras(lessonId);
    }


    // ------------------------------------------------------------ admin: reviewing

    PageResponse<AdminSubmissionRow> searchSubmissions(Set<String> statuses, Set<String> checks, UUID courseId, int page, int size) {
        Set<AssignmentSubmission.Status> filter = statuses == null || statuses.isEmpty()
                ? EnumSet.allOf(AssignmentSubmission.Status.class)
                : statuses.stream().map(AssignmentSubmission.Status::valueOf).collect(Collectors.toSet());
        Set<AssignmentSubmission.Check> results = checks == null || checks.isEmpty()
                ? EnumSet.allOf(AssignmentSubmission.Check.class)
                : checks.stream().map(AssignmentSubmission.Check::valueOf).collect(Collectors.toSet());
        boolean waiting = filter.equals(EnumSet.of(AssignmentSubmission.Status.PENDING));
        // Oldest first while waiting (fair queue), newest first otherwise.
        Sort sort = Sort.by(waiting ? Sort.Direction.ASC : Sort.Direction.DESC, "submittedAt");
        var result = submissionRepo.search(filter, results, courseId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort));
        Map<UUID, StudentRef> students = studentDirectory.findAllById(
                result.getContent().stream().map(AssignmentSubmission::getStudentId).collect(Collectors.toSet()));
        return PageResponse.of(result, s -> row(s, students.get(s.getStudentId())));
    }

    AdminSubmissionDetail submission(UUID submissionId) {
        AssignmentSubmission s = submissionRepo.findLive(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found."));
        Assignment a = s.getAssignment();
        List<SubmissionView> previous = submissionRepo
                .findByStudentIdAndAssignmentIdInOrderBySubmittedAtDesc(s.getStudentId(), List.of(a.getId())).stream()
                .filter(other -> !other.getId().equals(s.getId())).map(AssignmentService::view).toList();
        return new AdminSubmissionDetail(row(s, studentDirectory.findById(s.getStudentId()).orElse(null)), s.getCode(),
                s.getStudentNote(), s.getFeedback(), s.getCorrectedSolution(), a.getInstructions(), a.getLanguage(),
                a.getSolution(), a.getSolutionExplanation(), previous, s.getCheckDetails());
    }

    @Transactional
    AdminSubmissionDetail review(UUID submissionId, SubmissionReviewRequest request) {
        AssignmentSubmission s = submissionRepo.findLive(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found."));
        var status = AssignmentSubmission.Status.valueOf(request.status());
        boolean news = status != s.getStatus();
        s.setStatus(status);
        s.setFeedback(request.feedback().trim());
        s.setCorrectedSolution(blankToNull(request.correctedSolution()));
        s.setReviewedAt(Instant.now());
        Assignment a = s.getAssignment();
        if (news) events.publishEvent(new AssignmentReviewed(s.getStudentId(), a.getLesson().getId(), a.getId(), a.getTitle(), status == AssignmentSubmission.Status.APPROVED));
        ActivityNote.about(a.getTitle());
        return submission(submissionId);
    }

    @Transactional
    AdminSubmissionDetail checkAgain(UUID submissionId) {
        AssignmentSubmission s = submissionRepo.findLive(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found."));
        s.askForCheck();
        events.publishEvent(new SubmissionChecker.CheckAsked());
        ActivityNote.about(s.getAssignment().getTitle());
        return submission(submissionId);
    }

    @Override
    public long pendingSubmissions() {
        return submissionRepo.countByStatus(AssignmentSubmission.Status.PENDING);
    }

    // ------------------------------------------------------------ helpers

    private List<ResourceView> resources(UUID lessonId) {
        return resourceRepo.findByLessonIdOrderByOrderIndexAsc(lessonId).stream().map(r -> new ResourceView(
                r.getId(), r.getTitle(), r.getUrl(), r.getFileName(), r.getFileSize(),
                r.getFileKey() == null ? null : "/api/lessons/" + lessonId + "/resources/" + r.getId() + "/file")).toList();
    }

    private LessonResource newResource(UUID lessonId, String title) {
        LessonResource resource = new LessonResource();
        resource.setLesson(curriculum.lesson(lessonId));
        resource.setTitle(title.trim());
        Positioned.insertAt(resourceRepo.findByLessonIdOrderByOrderIndexAsc(lessonId), resource, null);
        return resource;
    }

    private AdminAssignment adminView(Assignment a) {
        return new AdminAssignment(a.getId(), a.getLesson().getId(), a.getTitle(), a.getInstructions(), List.copyOf(a.getExamples()), List.copyOf(a.getChecks()), a.getLanguage(),
                a.getStarterCode(), a.getSolution(), a.getSolutionExplanation(), a.getOrderIndex(),
                submissionRepo.countByAssignmentId(a.getId()),
                submissionRepo.countByAssignmentIdAndStatus(a.getId(), AssignmentSubmission.Status.PENDING));
    }

    private AdminSubmissionRow row(AssignmentSubmission s, StudentRef student) {
        Assignment a = s.getAssignment();
        Lesson lesson = a.getLesson();
        return new AdminSubmissionRow(s.getId(), s.getStatus().name(), s.getSubmittedAt(), s.getReviewedAt(),
                s.getSubmittedAt().plus(FEEDBACK_WITHIN), s.getStudentId(),
                student == null ? "Deleted student" : student.name(), student == null ? null : student.email(),
                a.getId(), a.getTitle(), lesson.getId(), lesson.getTitle(), lesson.getCourse().getId(),
                lesson.getCourse().getTitle(), submissionRepo.countByStudentIdAndAssignmentId(s.getStudentId(), a.getId()),
                s.getCheckResult().name());
    }

    static SubmissionView view(AssignmentSubmission s) {
        return new SubmissionView(s.getId(), s.getAssignment().getId(), s.getCode(), s.getStudentNote(),
                s.getStatus().name(), s.getFeedback(), s.getCorrectedSolution(), s.getSubmittedAt(), s.getReviewedAt(),
                s.getSubmittedAt().plus(FEEDBACK_WITHIN));
    }

    private static void apply(Assignment assignment, AssignmentRequest request) {
        assignment.setTitle(request.title().trim());
        assignment.setInstructions(request.instructions().trim());
        if (request.examples() != null) {
            assignment.getExamples().clear();
            for (AssignmentExample example : request.examples()) {
                assignment.getExamples().add(new AssignmentExample(blankToNull(example.input()), example.output(), blankToNull(example.explanation())));
            }
        }
        if (request.checks() != null) {
            assignment.getChecks().clear();
            assignment.getChecks().addAll(request.checks());
        }
        assignment.setLanguage(request.language());
        assignment.setStarterCode(blankToNull(request.starterCode()));
        assignment.setSolution(blankToNull(request.solution()));
        assignment.setSolutionExplanation(blankToNull(request.solutionExplanation()));
    }

    private LessonResource resource(UUID id) {
        return resourceRepo.findById(id).orElseThrow(() -> new NotFoundException("Resource not found."));
    }

    private Assignment assignment(UUID id) {
        return assignmentRepo.findById(id).orElseThrow(() -> new NotFoundException("Assignment not found."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
