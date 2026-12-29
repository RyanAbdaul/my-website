package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Paths: courses in an order, with a boss at the end of each. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PathService {

    private final CoursePathRepo paths;
    private final CourseRepo courses;
    private final CourseProjectRepo projects;
    private final CourseProjectService bosses;
    private final CatalogService catalog;

    // ------------------------------------------------------------ for visitors and students

    /** {@code studentId} is null for somebody who isn't signed in. */
    List<PathView> published(UUID studentId) {
        return views(paths.findAllByOrderByOrderIndexAsc().stream().filter(path -> path.getStatus().listed()).toList(), studentId);
    }

    /** The admin can also open the map of a draft, and of a path that comes soon. */
    PathView get(UUID pathId, UUID studentId, boolean admin) {
        CoursePath path = require(pathId);
        if (!admin && !path.getStatus().mapOpen()) throw new NotFoundException("Path not found.");
        return views(List.of(path), studentId).getFirst();
    }

    /** Everything the paths need is asked for once, however many courses there are. */
    private List<PathView> views(List<CoursePath> shown, UUID studentId) {
        Set<UUID> ids = shown.stream().flatMap(path -> path.courses().stream()).collect(Collectors.toSet());
        if (ids.isEmpty()) return shown.stream().map(path -> view(path, List.of())).toList();
        List<Course> found = courses.findAllById(ids).stream().filter(course -> course.getStatus().onPaths()).toList();
        Map<UUID, Course> byId = found.stream().collect(Collectors.toMap(Course::getId, Function.identity()));
        Map<UUID, CourseResponse> cards = catalog.toResponses(found).stream().collect(Collectors.toMap(CourseResponse::id, Function.identity()));
        Set<UUID> withProject = new HashSet<>(projects.coursesWithProject(ids));
        Map<UUID, ProjectSubmission> wins = bosses.winsByCourse(studentId);

        return shown.stream().map(path -> view(path, path.courses().stream().map(byId::get).filter(Objects::nonNull).map(course -> {
            ProjectSubmission win = wins.get(course.getId());
            return new PathCourseView(cards.get(course.getId()), win == null ? course.getBoss() : win.getBeatenBoss(), course.getMapScene(),
                    // The boss of a course that comes soon is still asleep.
                    course.getStatus().listed() && withProject.contains(course.getId()), win == null ? null : win.getReviewedAt());
        }).toList())).toList();
    }

    private static PathView view(CoursePath path, List<PathCourseView> itsCourses) {
        return new PathView(path.getId(), path.getTitle(), path.getDescription(), path.getStatus(), itsCourses);
    }

    // ------------------------------------------------------------ for the admin

    List<AdminPath> listForAdmin() {
        return paths.findAllByOrderByOrderIndexAsc().stream().map(PathService::adminView).toList();
    }

    AdminPath getForAdmin(UUID pathId) {
        return adminView(require(pathId));
    }

    /** A new path goes to the end. */
    @Transactional
    AdminPath create(PathRequest request) {
        CoursePath path = new CoursePath();
        path.setOrderIndex(paths.findAllByOrderByOrderIndexAsc().stream().mapToInt(CoursePath::getOrderIndex).max().orElse(0) + 1);
        apply(path, request);
        return adminView(paths.save(path));
    }

    @Transactional
    AdminPath update(UUID pathId, PathRequest request) {
        CoursePath path = require(pathId);
        apply(path, request);
        return adminView(path);
    }

    /** To the trash. Its courses stay as they are. */
    @Transactional
    void delete(UUID pathId) {
        CoursePath path = require(pathId);
        path.setDeletedAt(Instant.now());
        ActivityNote.about(path.getTitle());
    }

    @Transactional
    List<AdminPath> reorder(List<UUID> ids) {
        Map<UUID, CoursePath> byId = paths.findAll().stream().collect(Collectors.toMap(CoursePath::getId, Function.identity()));
        if (ids.size() != byId.size() || !byId.keySet().equals(new HashSet<>(ids))) {
            throw new BadRequestException("The new order must list every item exactly once.");
        }
        for (int i = 0; i < ids.size(); i++) byId.get(ids.get(i)).setOrderIndex(i + 1);
        return ids.stream().map(byId::get).map(PathService::adminView).toList();
    }

    private void apply(CoursePath path, PathRequest request) {
        List<UUID> chosen = request.courseIds().stream().distinct().toList();
        requireCourses(chosen);
        path.setTitle(request.title().trim());
        path.setDescription(request.description() == null ? "" : request.description().trim());
        path.setStatus(request.status());
        // The same list object: Hibernate then only changes the rows that are different.
        path.getCourseIds().clear();
        path.getCourseIds().addAll(chosen);
        ActivityNote.about(path.getTitle());
    }

    private void requireCourses(Collection<UUID> ids) {
        if (courses.findAllById(ids).size() != ids.size()) throw new BadRequestException("One of these courses doesn't exist any more.");
    }

    private CoursePath require(UUID pathId) {
        return paths.findById(pathId).orElseThrow(() -> new NotFoundException("Path not found."));
    }

    private static AdminPath adminView(CoursePath path) {
        return new AdminPath(path.getId(), path.getTitle(), path.getDescription(), path.getStatus(), path.courses());
    }
}
