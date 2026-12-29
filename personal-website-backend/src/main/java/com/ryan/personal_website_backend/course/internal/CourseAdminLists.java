package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.PinSource;
import com.ryan.personal_website_backend.shared.TodayItem;
import com.ryan.personal_website_backend.shared.TodaySource;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Courses in the admin's shared lists: code to review, drafts to finish, and pins. */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CourseAdminLists implements TodaySource, PinSource {

    private final AssignmentService assignments;
    private final CourseProjectService projects;
    private final CourseRepo courses;
    private final LessonRepo lessons;

    @Override
    public List<TodayItem> today() {
        Stream<TodayItem> code = assignments.searchSubmissions(Set.of("PENDING"), null, null, 0, LIMIT).items().stream()
                .map(s -> new TodayItem("SUBMISSION", s.studentName() + ", " + s.assignmentTitle(), s.courseTitle(),
                        s.submittedAt(), s.feedbackDueBy(), "/admin/submissions/" + s.id()));
        Stream<TodayItem> finals = projects.search(Set.of("PENDING"), 0, LIMIT).items().stream()
                .map(s -> new TodayItem("PROJECT", s.studentName() + ", " + s.projectTitle(), s.courseTitle(),
                        s.submittedAt(), s.feedbackDueBy(), "/admin/projects-to-review/" + s.id()));
        Stream<TodayItem> draftCourses = courses.findByStatusOrderByCreateTimeAsc(CourseStatus.DRAFT, PageRequest.of(0, LIMIT))
                .stream().map(c -> new TodayItem("DRAFT_COURSE", c.getTitle(), null,
                        c.getCreateTime().toInstant(), null, "/admin/courses/" + c.getId()));
        Stream<TodayItem> draftLessons = lessons.drafts(PageRequest.of(0, LIMIT)).stream()
                .map(l -> new TodayItem("DRAFT_LESSON", l.getTitle(), l.getCourse().getTitle(),
                        l.getCreateTime().toInstant(), null, "/admin/courses/" + l.getCourse().getId() + "?lesson=" + l.getId()));
        return Stream.of(code, finals, draftCourses, draftLessons).flatMap(items -> items).toList();
    }

    @Override
    public String pinKind() {
        return "COURSE";
    }

    @Override
    public Map<UUID, Target> findPublic(Collection<UUID> ids) {
        return courses.findAllById(ids).stream().filter(c -> c.getStatus().listed())
                .collect(Collectors.toMap(Course::getId, c -> new Target(c.getTitle(), "/courses/" + c.getId())));
    }
}
