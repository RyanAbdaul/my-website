package com.ryan.personal_website_backend.course.internal;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.YouTubeLinks;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * What Claude can do with courses, classes and paths. The services replace every field on an update, so each task here
 * starts from what is there and changes only what was given. Every answer is read again after the change.
 */
@Component
@Validated
@RequiredArgsConstructor
class CoursesForClaude {

    private static final String LINK = "^$|^https?://\\S+$", LINK_MESSAGE = "must be a full link that starts with https://";
    private static final String STATUSES = "DRAFT (only Ryan sees it), COMING_SOON (announced and locked), ACTIVE (in progress and open), PAUSED (open, new videos take a break), "
            + "ON_HOLD (nobody new can join, students go on), COMPLETED (everything is there)";

    // ---------------------------------------------------------------- what Claude reads

    record CourseRow(UUID id, String title, CourseStatus status, BigDecimal price, long classes) {
    }

    /** {@code page}: where it is on the site. */
    record CourseText(UUID id, String title, String description, CourseStatus status, BigDecimal price, String thumbnailLink, int freeLessons, String page,
                      List<SectionText> sections, List<ClassText> classesWithoutUnit) {
    }

    record SectionText(UUID id, String title, String description, List<UnitText> units) {
    }

    record UnitText(UUID id, String title, String description, List<ClassText> classes) {
    }

    record ClassText(UUID id, String title, String videoLink, Integer minutes, boolean freePreview, String status, long assignments) {
    }

    record PathText(UUID id, String title, String description, PathStatus status, PathKind kind, BigDecimal price, List<PathCourse> courses, String page) {
    }

    record PathCourse(UUID id, String title) {
    }

    record AssignmentText(UUID id, String title, String language, String instructions) {
    }

    record ClassAssignments(UUID classId, String classTitle, List<AssignmentText> assignments) {
    }

    // ---------------------------------------------------------------- what Claude sends; a field with @JsonProperty may be left out

    record NewClass(
            @JsonPropertyDescription("Title") @NotBlank @Size(max = 255) String title,
            @JsonProperty @JsonPropertyDescription("YouTube link; may be missing while there is no video yet") @Pattern(regexp = LINK, message = LINK_MESSAGE) String videoLink,
            @JsonProperty @JsonPropertyDescription("Length in minutes, if known") @Min(1) @Max(1440) Integer minutes,
            @JsonProperty @JsonPropertyDescription("Whether anyone can watch it for free") Boolean freePreview) {
    }

    record NewExample(
            @JsonProperty @JsonPropertyDescription("What goes in; missing for a task that only prints") @Size(max = 4000) String input,
            @JsonPropertyDescription("What must come out") @NotBlank @Size(max = 4000) String output,
            @JsonProperty @JsonPropertyDescription("Only when the output doesn't speak for itself") @Size(max = 2000) String explanation) {
    }

    private final CatalogService catalog;
    private final CurriculumService curriculum;
    private final PathService paths;
    private final AssignmentService assignments;
    private final LessonRepo lessons;
    private final SectionRepo sections;
    private final UnitRepo units;

    // ---------------------------------------------------------------- courses

    @McpTool(name = "list_courses", title = "List the courses", description = "All courses with their id, status and price, also drafts.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public List<CourseRow> listCourses() {
        return catalog.listForAdmin().stream().map(c -> new CourseRow(c.id(), c.title(), c.status(), c.price(), c.lessonCount())).toList();
    }

    @McpTool(name = "get_course", title = "Read a course", description = "One course with its sections, units and classes, and their ids.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public CourseText getCourse(@McpToolParam(description = "Id of the course") UUID courseId) {
        return course(courseId);
    }

    @McpTool(name = "create_course", title = "Add a course", description = "Makes a new course without sections. It is a draft unless Ryan asked for another status.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public CourseText createCourse(
            @McpToolParam(description = "Title") @NotBlank @Size(max = 255) String title,
            @McpToolParam(description = "What visitors read about it") @NotBlank String description,
            @McpToolParam(description = "Price in Egyptian pounds; 0 for a free course. Ask Ryan when it wasn't said") @NotNull @DecimalMin("0.0") BigDecimal price,
            @McpToolParam(description = "Link to its picture", required = false) @Pattern(regexp = LINK, message = LINK_MESSAGE) String thumbnailLink,
            @McpToolParam(description = "How many of its first classes anyone can watch", required = false) @Min(0) @Max(1000) Integer freeLessons,
            @McpToolParam(description = "One of " + STATUSES, required = false) CourseStatus status) {
        if (catalog.listForAdmin().stream().anyMatch(c -> c.title().equalsIgnoreCase(title.trim()))) throw new ConflictException("There is already a course with this title.");
        return course(catalog.create(new CourseRequest(title, description, price, thumbnailLink, status == null ? CourseStatus.DRAFT : status, freeLessons, null)).id());
    }

    @McpTool(name = "update_course", title = "Edit a course", description = "Changes only what is given; the rest stays. The price can only change before the course is on sale. For the status use set_course_status.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public CourseText updateCourse(
            @McpToolParam(description = "Id of the course") UUID courseId,
            @McpToolParam(description = "New title", required = false) @Size(min = 1, max = 255) String title,
            @McpToolParam(description = "New description", required = false) @Size(min = 1) String description,
            @McpToolParam(description = "New price in Egyptian pounds", required = false) @DecimalMin("0.0") BigDecimal price,
            @McpToolParam(description = "Link to its picture; empty text removes it", required = false) @Pattern(regexp = LINK, message = LINK_MESSAGE) String thumbnailLink,
            @McpToolParam(description = "How many of its first classes anyone can watch", required = false) @Min(0) @Max(1000) Integer freeLessons) {
        Course now = catalog.require(courseId, true);
        boolean onSale = now.getStatus() != CourseStatus.DRAFT && now.getStatus() != CourseStatus.COMING_SOON;
        if (price != null && onSale && price.compareTo(now.getPrice()) != 0) {
            throw new BadRequestException("This course is already on sale, so only Ryan can change its price, in the admin panel.");
        }
        catalog.update(courseId, new CourseRequest(title == null ? now.getTitle() : title, description == null ? now.getDescription() : description,
                price == null ? now.getPrice() : price, thumbnailLink == null ? now.getThumbnailLink() : thumbnailLink, now.getStatus(), freeLessons, null));
        return course(courseId);
    }

    @McpTool(name = "set_course_status", title = "Change the status of a course", description = "Changes only the status. One of " + STATUSES + ", ARCHIVED (hidden, its students keep it).",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public CourseText setCourseStatus(@McpToolParam(description = "Id of the course") UUID courseId, @McpToolParam(description = "The new status") @NotNull CourseStatus status) {
        Course now = catalog.require(courseId, true);
        catalog.update(courseId, new CourseRequest(now.getTitle(), now.getDescription(), now.getPrice(), now.getThumbnailLink(), status, null, null));
        CourseText course = course(courseId);
        ActivityNote.about(course.title() + ": " + status);
        return course;
    }

    // ---------------------------------------------------------------- sections and units

    @McpTool(name = "add_section", title = "Add a section", description = "Adds a section to a course. Classes go into units, so add a unit to it next.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public CourseText addSection(
            @McpToolParam(description = "Id of the course") UUID courseId,
            @McpToolParam(description = "Title") @NotBlank @Size(max = 255) String title,
            @McpToolParam(description = "Description", required = false) @Size(max = 5000) String description,
            @McpToolParam(description = "Its place, 1 for the first; the end when missing", required = false) @Min(1) Integer position) {
        catalog.require(courseId, true);
        if (sections.findByCourseIdOrderByOrderIndexAsc(courseId).stream().anyMatch(s -> s.getTitle().equalsIgnoreCase(title.trim()))) throw new ConflictException("The course already has a section with this title.");
        curriculum.createSection(courseId, new SectionRequest(title, description, position));
        return named(title, courseId);
    }

    @McpTool(name = "update_section", title = "Edit a section", description = "Changes only what is given: title, description or place.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public CourseText updateSection(
            @McpToolParam(description = "Id of the section") UUID sectionId,
            @McpToolParam(description = "New title", required = false) @Size(min = 1, max = 255) String title,
            @McpToolParam(description = "New description", required = false) @Size(max = 5000) String description,
            @McpToolParam(description = "New place, 1 for the first", required = false) @Min(1) Integer position) {
        Section now = curriculum.section(sectionId);
        curriculum.updateSection(sectionId, new SectionRequest(title == null ? now.getTitle() : title, description == null ? now.getDescription() : description, position));
        return named(now.getTitle(), now.getCourse().getId());
    }

    @McpTool(name = "add_unit", title = "Add a unit", description = "Adds a unit to a section. Classes go into units.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public CourseText addUnit(
            @McpToolParam(description = "Id of the section") UUID sectionId,
            @McpToolParam(description = "Title") @NotBlank @Size(max = 255) String title,
            @McpToolParam(description = "Description", required = false) @Size(max = 5000) String description,
            @McpToolParam(description = "Its place, 1 for the first; the end when missing", required = false) @Min(1) Integer position) {
        Section section = curriculum.section(sectionId);
        if (units.findBySectionIdOrderByOrderIndexAsc(sectionId).stream().anyMatch(u -> u.getTitle().equalsIgnoreCase(title.trim()))) throw new ConflictException("The section already has a unit with this title.");
        curriculum.createUnit(sectionId, new UnitRequest(title, description, position, null));
        return named(title, section.getCourse().getId());
    }

    @McpTool(name = "update_unit", title = "Edit a unit", description = "Changes only what is given: title, description or place.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public CourseText updateUnit(
            @McpToolParam(description = "Id of the unit") UUID unitId,
            @McpToolParam(description = "New title", required = false) @Size(min = 1, max = 255) String title,
            @McpToolParam(description = "New description", required = false) @Size(max = 5000) String description,
            @McpToolParam(description = "New place, 1 for the first", required = false) @Min(1) Integer position) {
        Unit now = curriculum.unit(unitId);
        curriculum.updateUnit(unitId, new UnitRequest(title == null ? now.getTitle() : title, description == null ? now.getDescription() : description, position, null));
        return named(now.getTitle(), now.getSection().getCourse().getId());
    }

    // ---------------------------------------------------------------- classes

    @McpTool(name = "add_classes", title = "Add classes", description = "Adds one or more classes (videos) at the end of a unit, in the given order. They are drafts unless publish is true. "
            + "Refused when the course already has a class with the same title or video.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public CourseText addClasses(
            @McpToolParam(description = "Id of the unit") UUID unitId,
            @McpToolParam(description = "The classes") @NotEmpty @Size(max = 200) List<@NotNull @Valid NewClass> classes,
            @McpToolParam(description = "true only when Ryan wants visitors to see them now", required = false) Boolean publish) {
        UUID courseId = curriculum.unit(unitId).getSection().getCourse().getId();
        List<Lesson> there = lessons.findByCourseId(courseId);
        for (int i = 0; i < classes.size(); i++) {
            NewClass one = classes.get(i);
            Stream<NewClass> before = classes.subList(0, i).stream();
            if (there.stream().anyMatch(l -> same(one, l.getTitle(), l.getVideoLink())) || before.anyMatch(other -> same(one, other.title(), other.videoLink()))) {
                throw new ConflictException("The course already has a class with the title or video of \"" + one.title() + "\".");
            }
        }
        curriculum.createLessons(unitId, classes.stream().map(one -> new LessonRequest(one.title(), one.videoLink(), one.minutes(), one.freePreview(), null, !Boolean.TRUE.equals(publish))).toList());
        return named(classes.size() == 1 ? classes.getFirst().title() : classes.size() + " classes, from \"" + classes.getFirst().title() + "\"", courseId);
    }

    @McpTool(name = "update_class", title = "Edit a class", description = "Changes only what is given. published: true shows it to visitors, false hides it.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public CourseText updateClass(
            @McpToolParam(description = "Id of the class") UUID classId,
            @McpToolParam(description = "New title", required = false) @Size(min = 1, max = 255) String title,
            @McpToolParam(description = "New YouTube link; empty text removes it", required = false) @Pattern(regexp = LINK, message = LINK_MESSAGE) String videoLink,
            @McpToolParam(description = "Length in minutes", required = false) @Min(1) @Max(1440) Integer minutes,
            @McpToolParam(description = "Whether anyone can watch it for free", required = false) Boolean freePreview,
            @McpToolParam(description = "Whether visitors see it", required = false) Boolean published) {
        Lesson now = curriculum.lesson(classId);
        curriculum.updateLesson(classId, new LessonRequest(title == null ? now.getTitle() : title, videoLink == null ? now.getVideoLink() : videoLink,
                minutes == null ? now.getDurationMinutes() : minutes, freePreview == null ? now.isFreePreview() : freePreview, null, published == null ? null : !published));
        return named(now.getTitle(), now.getCourse().getId());
    }

    @McpTool(name = "move_class", title = "Move a class", description = "Moves a class to another place or another unit of the same course.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public CourseText moveClass(
            @McpToolParam(description = "Id of the class") UUID classId,
            @McpToolParam(description = "Id of the unit it goes to; its present unit to only change the place") UUID unitId,
            @McpToolParam(description = "Its place in the unit, 1 for the first; the end when missing", required = false) @Min(1) Integer position) {
        Lesson now = curriculum.lesson(classId);
        UUID courseId = now.getCourse().getId();
        if (!curriculum.unit(unitId).getSection().getCourse().getId().equals(courseId)) throw new BadRequestException("This unit is in another course.");
        curriculum.moveLesson(classId, new MoveRequest(unitId, position));
        return named(now.getTitle(), courseId);
    }

    // ---------------------------------------------------------------- assignments

    @McpTool(name = "list_assignments", title = "List the assignments of a class", description = "The assignments of one class, without the answers of students.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public ClassAssignments listAssignments(@McpToolParam(description = "Id of the class") UUID classId) {
        return assignmentsOf(assignments.adminExtras(classId));
    }

    @McpTool(name = "add_assignment", title = "Add an assignment", description = "Adds an assignment to a class. In English only; the title starts with its level, like \"[Easy] Reverse a string\". "
            + "Students of a published class see it right away.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public ClassAssignments addAssignment(
            @McpToolParam(description = "Id of the class") UUID classId,
            @McpToolParam(description = "Title that starts with [Easy], [Medium] or [Hard]") @NotBlank @Size(max = 255)
            @Pattern(regexp = "^\\[(Easy|Medium|Hard)] .+", message = "must start with [Easy], [Medium] or [Hard]") String title,
            @McpToolParam(description = "The task, in Markdown") @NotBlank @Size(max = 20_000) String instructions,
            @McpToolParam(description = "java, python, sql, javascript, typescript, html, css or text") @NotBlank @Pattern(regexp = "java|python|sql|javascript|typescript|html|css|text") String language,
            @McpToolParam(description = "Code the student starts with", required = false) @Size(max = 50_000) String starterCode,
            @McpToolParam(description = "The model solution; students see it after their review", required = false) @Size(max = 50_000) String solution,
            @McpToolParam(description = "Why the solution works", required = false) @Size(max = 20_000) String solutionExplanation,
            @McpToolParam(description = "Up to 20 examples of input and output", required = false) @Size(max = 20) List<@NotNull @Valid NewExample> examples) {
        AdminLessonExtras there = assignments.adminExtras(classId);
        if (there.assignments().stream().anyMatch(a -> a.title().equalsIgnoreCase(title.trim()))) throw new ConflictException("The class already has an assignment with this title.");
        AdminLessonExtras now = assignments.createAssignment(classId, new AssignmentRequest(title, instructions,
                examples == null ? null : examples.stream().map(e -> new AssignmentExample(e.input(), e.output(), e.explanation())).toList(), null, language, starterCode, solution, solutionExplanation));
        ActivityNote.about(title.trim());
        return assignmentsOf(now);
    }

    // ---------------------------------------------------------------- paths

    @McpTool(name = "list_paths", title = "List the paths", description = "All paths with their courses in order, also drafts.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public List<PathText> listPaths() {
        return paths.listForAdmin().stream().map(this::path).toList();
    }

    @McpTool(name = "create_path", title = "Add a path", description = "Makes a path, or a package, of courses that exist already. It is a draft unless Ryan asked for another status. While a path with a price is on the site, its courses without a price of their own are sold only with it.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public PathText createPath(
            @McpToolParam(description = "Title") @NotBlank @Size(max = 255) String title,
            @McpToolParam(description = "What visitors read about it", required = false) @Size(max = 5000) String description,
            @McpToolParam(description = "Ids of its courses, in order") @NotNull @Size(max = 100) List<@NotNull UUID> courseIds,
            @McpToolParam(description = "One of " + STATUSES, required = false) PathStatus status,
            @McpToolParam(description = "PATH (a road with a map; the default) or PACKAGE (courses sold together for less than one by one)", required = false) PathKind kind,
            @McpToolParam(description = "Price of all of it in Egyptian pounds. A path without one is free; a package needs one. Ask Ryan when it wasn't said", required = false) @DecimalMin("0.0") BigDecimal price) {
        if (paths.listForAdmin().stream().anyMatch(p -> p.title().equalsIgnoreCase(title.trim()))) throw new ConflictException("There is already a path with this title.");
        return path(paths.create(new PathRequest(title, description, status == null ? PathStatus.DRAFT : status, kind, price, courseIds)));
    }

    @McpTool(name = "update_path", title = "Edit a path", description = "Changes only what is given. courseIds is the whole new list in order, so start from the present one. Whoever bought the path also gets a course that is added to it. The price can only change before the path is on sale.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public PathText updatePath(
            @McpToolParam(description = "Id of the path") UUID pathId,
            @McpToolParam(description = "New title", required = false) @Size(min = 1, max = 255) String title,
            @McpToolParam(description = "New description", required = false) @Size(max = 5000) String description,
            @McpToolParam(description = "Ids of all its courses, in order", required = false) @Size(max = 100) List<@NotNull UUID> courseIds,
            @McpToolParam(description = "New price in Egyptian pounds", required = false) @DecimalMin("0.0") BigDecimal price) {
        AdminPath now = paths.getForAdmin(pathId);
        if (price != null && now.status().mapOpen() && price.compareTo(now.price()) != 0) {
            throw new BadRequestException("This is already on the site, so only Ryan can change its price, in the admin panel.");
        }
        return path(paths.update(pathId, new PathRequest(title == null ? now.title() : title, description == null ? now.description() : description, now.status(), null, price, courseIds == null ? now.courseIds() : courseIds)));
    }

    @McpTool(name = "set_path_status", title = "Change the status of a path", description = "Changes only the status of the path, not of its courses. One of " + STATUSES + ".",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public PathText setPathStatus(@McpToolParam(description = "Id of the path") UUID pathId, @McpToolParam(description = "The new status") @NotNull PathStatus status) {
        AdminPath now = paths.getForAdmin(pathId);
        PathText path = path(paths.update(pathId, new PathRequest(now.title(), now.description(), status, null, null, now.courseIds())));
        ActivityNote.about(path.title() + ": " + status);
        return path;
    }

    // ---------------------------------------------------------------- helpers

    private CourseText named(String item, UUID courseId) {
        CourseText course = course(courseId);
        ActivityNote.about(item.trim() + " (" + course.title() + ")");
        return course;
    }

    private CourseText course(UUID courseId) {
        lessons.flush();
        CourseResponse c = catalog.get(courseId, true);
        CurriculumResponse outline = curriculum.adminCurriculum(courseId);
        ActivityNote.about(c.title());
        return new CourseText(c.id(), c.title(), c.description(), c.status(), c.price(), c.thumbnailLink(), c.freeLessons(), "/courses/" + c.id(),
                outline.sections().stream().map(s -> new SectionText(s.id(), s.title(), s.description(),
                        s.units().stream().map(u -> new UnitText(u.id(), u.title(), u.description(), classes(u.lessons()))).toList())).toList(),
                classes(outline.unassignedLessons()));
    }

    private static List<ClassText> classes(List<LessonView> shown) {
        return shown.stream().map(l -> new ClassText(l.id(), l.title(), l.videoLink(), l.durationMinutes(), l.freePreview(), l.draft() ? "DRAFT" : "PUBLISHED", l.assignmentCount())).toList();
    }

    private PathText path(AdminPath p) {
        var known = catalog.findAll(p.courseIds());
        return new PathText(p.id(), p.title(), p.description(), p.status(), p.kind(), p.price(),
                p.courseIds().stream().filter(known::containsKey).map(id -> new PathCourse(id, known.get(id).title())).toList(), "/paths/" + p.id() + (p.kind() == PathKind.PACKAGE ? "/offer" : ""));
    }

    private static ClassAssignments assignmentsOf(AdminLessonExtras extras) {
        ActivityNote.about(extras.lessonTitle());
        return new ClassAssignments(extras.lessonId(), extras.lessonTitle(), extras.assignments().stream().map(a -> new AssignmentText(a.id(), a.title(), a.language(), a.instructions())).toList());
    }

    private static boolean same(NewClass one, String title, String videoLink) {
        return one.title().trim().equalsIgnoreCase(title.trim()) || (video(one.videoLink()) != null && video(one.videoLink()).equals(video(videoLink)));
    }

    /** The same video can have different links. */
    private static String video(String link) {
        if (link == null || link.isBlank()) return null;
        try {
            return YouTubeLinks.videoId(link);
        } catch (RuntimeException notYouTube) {
            return link.trim();
        }
    }
}
