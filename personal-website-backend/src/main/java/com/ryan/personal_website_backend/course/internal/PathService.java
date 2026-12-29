package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.PathOffer;
import com.ryan.personal_website_backend.course.PathSales;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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

/** Paths: courses in an order, with a boss at the end of each. And packages: courses sold together. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PathService implements PathSales {

    private final CoursePathRepo paths;
    private final CourseRepo courses;
    private final CourseProjectRepo projects;
    private final CourseProjectService bosses;
    private final CatalogService catalog;
    private final CoursePrices prices;
    private final PathOwners owners;
    private final EnrollmentRepo enrollments;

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
        List<Course> found = courses.findAllById(ids).stream().filter(course -> course.getStatus().onPaths()).toList();
        Map<UUID, Course> byId = found.stream().collect(Collectors.toMap(Course::getId, Function.identity()));
        Map<UUID, CourseResponse> cards = catalog.toResponses(found).stream().collect(Collectors.toMap(CourseResponse::id, Function.identity()));
        Set<UUID> withProject = new HashSet<>(projects.coursesWithProject(ids));
        Map<UUID, ProjectSubmission> wins = bosses.winsByCourse(studentId);

        Set<UUID> owned = owners.pathsOf(studentId);
        Set<UUID> has = studentId == null ? Set.of() : new HashSet<>(enrollments.courseIdsOf(studentId));
        Set<UUID> inPaidPaths = prices.inPaidPaths();

        return shown.stream().map(path -> {
            List<Course> its = path.courses().stream().map(byId::get).filter(Objects::nonNull).toList();
            return new PathView(path.getId(), path.getTitle(), path.getDescription(), path.getStatus(), path.getKind(), path.getPrice(), regularPrice(path, its, inPaidPaths),
                    CoursePrices.oneByOne(its.stream().filter(course -> !has.contains(course.getId())).toList(), inPaidPaths),
                    forSale(path, its, inPaidPaths), owned.contains(path.getId()), cards(its, cards, withProject, wins));
        }).toList();
    }

    private static List<PathCourseView> cards(List<Course> its, Map<UUID, CourseResponse> cards, Set<UUID> withProject, Map<UUID, ProjectSubmission> wins) {
        return its.stream().map(course -> {
            ProjectSubmission win = wins.get(course.getId());
            return new PathCourseView(cards.get(course.getId()), win == null ? course.getBoss() : win.getBeatenBoss(), course.getMapScene(),
                    // The boss of a course that comes soon is still asleep.
                    course.getStatus().listed() && withProject.contains(course.getId()), win == null ? null : win.getReviewedAt());
        }).toList();
    }

    // ------------------------------------------------------------ what it costs

    /** The "instead of" price. Null when the courses can't all be bought alone, or together they aren't cheaper. */
    private static BigDecimal regularPrice(CoursePath path, List<Course> its, Set<UUID> inPaidPaths) {
        BigDecimal sum = path.hasPrice() ? CoursePrices.oneByOne(its, inPaidPaths) : null;
        return sum != null && sum.compareTo(path.getPrice()) > 0 ? sum : null;
    }

    /** At least one course must be ready to watch. A package must also really save money: the price of a course can change later. */
    private static boolean forSale(CoursePath path, List<Course> its, Set<UUID> inPaidPaths) {
        return path.hasPrice() && path.getStatus().joinable() && its.stream().anyMatch(course -> course.getStatus().listed())
                && (path.getKind() == PathKind.PATH || regularPrice(path, its, inPaidPaths) != null);
    }

    /** Those that visitors see on it. */
    private List<Course> shownCourses(CoursePath path) {
        return courses.findAllById(path.courses()).stream().filter(course -> course.getStatus().onPaths()).toList();
    }

    // ------------------------------------------------------------ PathSales API

    @Override
    public PathOffer requireForSale(UUID studentId, UUID pathId) {
        CoursePath path = require(pathId);
        List<Course> its = shownCourses(path);
        if (!forSale(path, its, prices.inPaidPaths())) throw new BadRequestException("This isn't for sale right now.");
        // Somebody can have every course and still not the path: they joined them while they were free, for example.
        if (owners.pathsOf(studentId).contains(pathId) || new HashSet<>(enrollments.courseIdsOf(studentId)).containsAll(its.stream().map(Course::getId).toList())) {
            throw new ConflictException("You already have all of these courses.");
        }
        return new PathOffer(path.getId(), path.getTitle(), path.getPrice());
    }

    @Override
    @Transactional
    public void give(UUID studentId, UUID pathId) {
        CoursePath path = require(pathId);
        owners.add(pathId, studentId);
        owners.open(path.courses(), studentId);
    }

    @Override
    @Transactional
    public void takeBack(UUID studentId, UUID pathId) {
        owners.remove(pathId, studentId);
    }

    @Override
    @Transactional
    public void giveAgain(UUID studentId, UUID courseId) {
        owners.open(List.of(courseId), studentId);
    }

    // ------------------------------------------------------------ for the admin

    List<AdminPath> listForAdmin() {
        return adminViews(paths.findAllByOrderByOrderIndexAsc());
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

    /** To the trash. Its courses stay as they are. Not when somebody paid for it: they still wait for its next courses. */
    @Transactional
    void delete(UUID pathId) {
        CoursePath path = require(pathId);
        if (owners.counts().containsKey(pathId)) throw new ConflictException("Students bought this, so it can't be deleted. Put it on hold instead: then nobody new can buy it.");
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
        return adminViews(ids.stream().map(byId::get).toList());
    }

    private void apply(CoursePath path, PathRequest request) {
        List<UUID> chosen = request.courseIds().stream().distinct().toList();
        requireCourses(chosen);
        path.setTitle(request.title().trim());
        path.setDescription(request.description() == null ? "" : request.description().trim());
        path.setStatus(request.status());
        if (request.kind() != null) path.setKind(request.kind());
        if (request.price() != null) path.setPrice(request.price());
        // The same list object: Hibernate then only changes the rows that are different.
        List<UUID> before = path.courses();
        path.getCourseIds().clear();
        path.getCourseIds().addAll(chosen);
        ActivityNote.about(path.getTitle());
        if (path.getKind() == PathKind.PACKAGE && path.getStatus().listed()) requireGoodPackage(path);
        // Those who bought it get what is new in it too.
        owners.open(chosen.stream().filter(id -> !before.contains(id)).toList());
    }

    /** "X instead of Y" has to be true. A draft may still be unfinished. */
    private void requireGoodPackage(CoursePath path) {
        List<Course> its = shownCourses(path);
        if (its.size() < 2) throw new BadRequestException("A package needs at least two courses that visitors can see.");
        if (!path.hasPrice()) throw new BadRequestException("Give the package a price.");
        BigDecimal alone = CoursePrices.oneByOne(its, prices.inPaidPaths());
        if (alone == null) throw new BadRequestException("One of these courses is sold only with a path. Give it a price of its own first.");
        if (alone.compareTo(path.getPrice()) <= 0) {
            throw new BadRequestException("One by one these courses cost " + alone.stripTrailingZeros().toPlainString() + " EGP, so the package has to cost less than that.");
        }
    }

    private void requireCourses(Collection<UUID> ids) {
        if (courses.findAllById(ids).size() != ids.size()) throw new BadRequestException("One of these courses doesn't exist any more.");
    }

    private CoursePath require(UUID pathId) {
        return paths.findById(pathId).orElseThrow(() -> new NotFoundException("Path not found."));
    }

    private AdminPath adminView(CoursePath path) {
        return adminViews(List.of(path)).getFirst();
    }

    private List<AdminPath> adminViews(List<CoursePath> shown) {
        Map<UUID, Long> bought = owners.counts();
        Set<UUID> inPaidPaths = prices.inPaidPaths();
        return shown.stream().map(path -> new AdminPath(path.getId(), path.getTitle(), path.getDescription(), path.getStatus(), path.getKind(), path.getPrice(),
                forSale(path, shownCourses(path), inPaidPaths), bought.getOrDefault(path.getId(), 0L), path.courses())).toList();
    }
}
