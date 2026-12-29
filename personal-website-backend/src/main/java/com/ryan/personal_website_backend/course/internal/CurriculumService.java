package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Course outline: course → sections → units → lessons. Every level keeps a 1-based,
 * gap-free {@code orderIndex}; creating, moving and deleting items renumbers siblings.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CurriculumService {

    private final CatalogService catalog;
    private final CoursePrices prices;
    private final SectionRepo sectionRepo;
    private final UnitRepo unitRepo;
    private final LessonRepo lessonRepo;
    private final LessonResourceRepo resourceRepo;
    private final AssignmentRepo assignmentRepo;

    // ------------------------------------------------------------ reading

    /**
     * The outline a viewer sees. {@code canWatch} decides, per lesson, whether the video link is revealed
     * (free lessons are always revealed).
     */
    List<SectionView> outline(UUID courseId, boolean viewerIsAdmin, Predicate<Lesson> canWatch) {
        catalog.require(courseId, viewerIsAdmin);
        return buildSections(courseId, canWatch, viewerIsAdmin);
    }

    CurriculumResponse adminCurriculum(UUID courseId) {
        Course course = catalog.require(courseId, true);
        Map<UUID, long[]> counts = extraCounts(courseId);
        List<LessonView> unassigned = lessonRepo.findByCourseIdAndUnitIsNullOrderByOrderIndexAsc(courseId).stream()
                .map(lesson -> view(lesson, true, lesson.isFreePreview(), counts)).toList();
        return new CurriculumResponse(courseId, course.getTitle(), buildSections(courseId, lesson -> true, true), unassigned);
    }

    private List<SectionView> buildSections(UUID courseId, Predicate<Lesson> canWatch, boolean withDrafts) {
        List<Section> sections = sectionRepo.findByCourseIdOrderByOrderIndexAsc(courseId);
        Map<UUID, long[]> counts = extraCounts(courseId);
        Map<UUID, List<Unit>> unitsBySection = unitRepo.findByCourseId(courseId).stream()
                .collect(Collectors.groupingBy(unit -> unit.getSection().getId()));
        List<Lesson> lessons = lessonRepo.findByCourseId(courseId).stream()
                .filter(lesson -> lesson.getUnit() != null && (withDrafts || !lesson.isDraft())).toList();
        Set<UUID> free = freeLessons(lessons);
        Map<UUID, List<Lesson>> lessonsByUnit = lessons.stream()
                .collect(Collectors.groupingBy(lesson -> lesson.getUnit().getId()));

        return sections.stream().map(section -> new SectionView(
                section.getId(), courseId, section.getTitle(), section.getDescription(), section.getOrderIndex(),
                sorted(unitsBySection.getOrDefault(section.getId(), List.of())).stream().map(unit -> new UnitView(
                        unit.getId(), section.getId(), unit.getTitle(), unit.getDescription(), unit.getOrderIndex(), unit.isFreePreview(),
                        sorted(lessonsByUnit.getOrDefault(unit.getId(), List.of())).stream()
                                .map(lesson -> view(lesson, free.contains(lesson.getId()) || canWatch.test(lesson), free.contains(lesson.getId()), counts))
                                .toList()
                )).toList()
        )).toList();
    }

    /** Whether anyone can watch the lesson, without an account or a payment. */
    boolean isFree(Lesson lesson) {
        return freeLessons(lessonRepo.findByCourseId(lesson.getCourse().getId())).contains(lesson.getId());
    }

    /**
     * The lessons of one course that anyone can watch: those the admin marked, those in a unit the admin marked, and
     * the first few published ones. That last rule leaves at least one video of a paid course locked, so a course
     * that is still short isn't given away.
     */
    private Set<UUID> freeLessons(List<Lesson> ofCourse) {
        List<Lesson> published = inCourseOrder(ofCourse);
        Set<UUID> free = ofCourse.stream()
                .filter(lesson -> lesson.isFreePreview() || lesson.getUnit() != null && lesson.getUnit().isFreePreview())
                .map(Lesson::getId).collect(Collectors.toSet());
        if (published.isEmpty()) return free;
        Course course = published.getFirst().getCourse();
        int most = prices.isFree(course) ? published.size() : published.size() - 1;
        published.stream().limit(Math.min(course.getFreeLessons(), most)).map(Lesson::getId).forEach(free::add);
        return free;
    }

    /** What students see of a course, from the first video to the last. */
    List<Lesson> publishedLessons(UUID courseId) {
        return inCourseOrder(lessonRepo.findByCourseId(courseId));
    }

    private static List<Lesson> inCourseOrder(List<Lesson> ofCourse) {
        return ofCourse.stream().filter(lesson -> lesson.getUnit() != null && !lesson.isDraft()).sorted(COURSE_ORDER).toList();
    }

    private static final Comparator<Lesson> COURSE_ORDER = Comparator
            .<Lesson, Positioned>comparing(lesson -> lesson.getUnit().getSection(), byPlace())
            .thenComparing(Lesson::getUnit, byPlace())
            .thenComparing(byPlace());

    static LessonView view(Lesson lesson, boolean revealVideo, boolean free, Map<UUID, long[]> counts) {
        long[] extras = counts.getOrDefault(lesson.getId(), new long[2]);
        return new LessonView(lesson.getId(), lesson.getCourse().getId(),
                lesson.getUnit() == null ? null : lesson.getUnit().getId(), lesson.getTitle(),
                revealVideo ? lesson.getVideoLink() : null, lesson.getDurationMinutes(), lesson.isFreePreview(), free,
                lesson.getOrderIndex(), lesson.getCreateTime() == null ? null : lesson.getCreateTime().toInstant(),
                !revealVideo, extras[0], extras[1], lesson.isDraft());
    }

    /** lessonId → [resources, assignments], for badges in the outline. */
    private Map<UUID, long[]> extraCounts(UUID courseId) {
        Map<UUID, long[]> counts = new java.util.HashMap<>();
        for (Object[] row : resourceRepo.countByLessonForCourse(courseId)) counts.computeIfAbsent((UUID) row[0], k -> new long[2])[0] = (Long) row[1];
        for (Object[] row : assignmentRepo.countByLessonForCourse(courseId)) counts.computeIfAbsent((UUID) row[0], k -> new long[2])[1] = (Long) row[1];
        return counts;
    }

    private static <T extends Positioned> List<T> sorted(List<T> items) {
        List<T> copy = new ArrayList<>(items);
        copy.sort(byPlace());
        return copy;
    }

    private static Comparator<Positioned> byPlace() {
        return Positioned.BY_POSITION.thenComparing(Positioned::getId, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    // ------------------------------------------------------------ sections

    @Transactional
    CurriculumResponse createSection(UUID courseId, SectionRequest request) {
        Section section = new Section();
        section.setCourse(catalog.require(courseId, true));
        section.setTitle(request.title().trim());
        section.setDescription(blankToNull(request.description()));
        Positioned.insertAt(sectionRepo.findByCourseIdOrderByOrderIndexAsc(courseId), section, request.position());
        sectionRepo.save(section);
        return adminCurriculum(courseId);
    }

    @Transactional
    CurriculumResponse updateSection(UUID sectionId, SectionRequest request) {
        Section section = section(sectionId);
        section.setTitle(request.title().trim());
        section.setDescription(blankToNull(request.description()));
        UUID courseId = section.getCourse().getId();
        if (request.position() != null) {
            Positioned.insertAt(sectionRepo.findByCourseIdOrderByOrderIndexAsc(courseId), section, request.position());
        }
        return adminCurriculum(courseId);
    }

    /** Moves the section with all its units and lessons to the trash; the shared time brings them back together. */
    @Transactional
    CurriculumResponse deleteSection(UUID sectionId) {
        Section section = section(sectionId);
        UUID courseId = section.getCourse().getId();
        Instant now = trashTime();
        for (Unit unit : unitRepo.findBySectionIdOrderByOrderIndexAsc(sectionId)) trashUnit(unit, now);
        section.setDeletedAt(now);
        ActivityNote.about(section.getTitle());
        sectionRepo.flush();
        Positioned.normalize(sectionRepo.findByCourseIdOrderByOrderIndexAsc(courseId));
        return adminCurriculum(courseId);
    }

    @Transactional
    CurriculumResponse reorderSections(UUID courseId, List<UUID> ids) {
        Positioned.reorder(sectionRepo.findByCourseIdOrderByOrderIndexAsc(courseId), ids);
        return adminCurriculum(courseId);
    }

    // ------------------------------------------------------------ units

    @Transactional
    CurriculumResponse createUnit(UUID sectionId, UnitRequest request) {
        Section section = section(sectionId);
        Unit unit = new Unit();
        unit.setSection(section);
        unit.setTitle(request.title().trim());
        unit.setDescription(blankToNull(request.description()));
        if (request.freePreview() != null) unit.setFreePreview(request.freePreview());
        Positioned.insertAt(unitRepo.findBySectionIdOrderByOrderIndexAsc(sectionId), unit, request.position());
        unitRepo.save(unit);
        return adminCurriculum(section.getCourse().getId());
    }

    @Transactional
    CurriculumResponse updateUnit(UUID unitId, UnitRequest request) {
        Unit unit = unit(unitId);
        unit.setTitle(request.title().trim());
        unit.setDescription(blankToNull(request.description()));
        if (request.freePreview() != null) unit.setFreePreview(request.freePreview());
        if (request.position() != null) {
            Positioned.insertAt(unitRepo.findBySectionIdOrderByOrderIndexAsc(unit.getSection().getId()), unit,
                    request.position());
        }
        return adminCurriculum(unit.getSection().getCourse().getId());
    }

    @Transactional
    CurriculumResponse deleteUnit(UUID unitId) {
        Unit unit = unit(unitId);
        UUID sectionId = unit.getSection().getId();
        UUID courseId = unit.getSection().getCourse().getId();
        trashUnit(unit, trashTime());
        ActivityNote.about(unit.getTitle());
        unitRepo.flush();
        Positioned.normalize(unitRepo.findBySectionIdOrderByOrderIndexAsc(sectionId));
        return adminCurriculum(courseId);
    }

    /** Moves a unit (with its lessons) to a section of the same course. */
    @Transactional
    CurriculumResponse moveUnit(UUID unitId, MoveRequest request) {
        Unit unit = unit(unitId);
        Section from = unit.getSection();
        Section to = section(request.targetId());
        if (!from.getCourse().getId().equals(to.getCourse().getId())) {
            throw new com.ryan.personal_website_backend.shared.BadRequestException(
                    "A unit can only be moved within the same course.");
        }
        unit.setSection(to);
        Positioned.insertAt(unitRepo.findBySectionIdOrderByOrderIndexAsc(to.getId()), unit, request.position());
        if (!from.getId().equals(to.getId())) {
            unitRepo.flush();
            Positioned.normalize(unitRepo.findBySectionIdOrderByOrderIndexAsc(from.getId()));
        }
        return adminCurriculum(to.getCourse().getId());
    }

    @Transactional
    CurriculumResponse reorderUnits(UUID sectionId, List<UUID> ids) {
        Section section = section(sectionId);
        Positioned.reorder(unitRepo.findBySectionIdOrderByOrderIndexAsc(sectionId), ids);
        return adminCurriculum(section.getCourse().getId());
    }

    // ------------------------------------------------------------ lessons

    @Transactional
    CurriculumResponse createLessons(UUID unitId, List<LessonRequest> requests) {
        Unit unit = unit(unitId);
        Course course = unit.getSection().getCourse();
        List<Lesson> siblings = new ArrayList<>(lessonRepo.findByUnitIdOrderByOrderIndexAsc(unitId));
        for (LessonRequest request : requests) {
            Lesson lesson = new Lesson();
            lesson.setCourse(course);
            lesson.setUnit(unit);
            apply(lesson, request);
            Positioned.insertAt(siblings, lesson, request.position());
            siblings.add(lesson);
            siblings.sort(Positioned.BY_POSITION);
            lessonRepo.save(lesson);
        }
        return adminCurriculum(course.getId());
    }

    @Transactional
    CurriculumResponse updateLesson(UUID lessonId, LessonRequest request) {
        Lesson lesson = lesson(lessonId);
        apply(lesson, request);
        if (request.position() != null && lesson.getUnit() != null) {
            Positioned.insertAt(lessonRepo.findByUnitIdOrderByOrderIndexAsc(lesson.getUnit().getId()), lesson,
                    request.position());
        }
        return adminCurriculum(lesson.getCourse().getId());
    }

    /** Only the lengths, so nothing else about the videos can change. Lessons of other courses are left alone. */
    @Transactional
    CurriculumResponse setLengths(UUID courseId, LessonLengths lengths) {
        lessonRepo.findAllById(lengths.minutes().keySet()).stream().filter(lesson -> lesson.getCourse().getId().equals(courseId))
                .forEach(lesson -> lesson.setDurationMinutes(lengths.minutes().get(lesson.getId())));
        return adminCurriculum(courseId);
    }

    @Transactional
    CurriculumResponse deleteLesson(UUID lessonId) {
        Lesson lesson = lesson(lessonId);
        UUID courseId = lesson.getCourse().getId();
        Unit unit = lesson.getUnit();
        lesson.setDeletedAt(trashTime());
        ActivityNote.about(lesson.getTitle());
        lessonRepo.flush();
        if (unit != null) Positioned.normalize(lessonRepo.findByUnitIdOrderByOrderIndexAsc(unit.getId()));
        return adminCurriculum(courseId);
    }

    /** Moves a lesson into a unit (possibly of another course) at a position. Also places unassigned lessons. */
    @Transactional
    CurriculumResponse moveLesson(UUID lessonId, MoveRequest request) {
        Lesson lesson = lesson(lessonId);
        Unit from = lesson.getUnit();
        Unit to = unit(request.targetId());
        lesson.setUnit(to);
        lesson.setCourse(to.getSection().getCourse());
        Positioned.insertAt(lessonRepo.findByUnitIdOrderByOrderIndexAsc(to.getId()), lesson, request.position());
        if (from != null && !from.getId().equals(to.getId())) {
            lessonRepo.flush();
            Positioned.normalize(lessonRepo.findByUnitIdOrderByOrderIndexAsc(from.getId()));
        }
        return adminCurriculum(lesson.getCourse().getId());
    }

    @Transactional
    CurriculumResponse reorderLessons(UUID unitId, List<UUID> ids) {
        Unit unit = unit(unitId);
        Positioned.reorder(lessonRepo.findByUnitIdOrderByOrderIndexAsc(unitId), ids);
        return adminCurriculum(unit.getSection().getCourse().getId());
    }

    private void trashUnit(Unit unit, Instant now) {
        lessonRepo.findByUnitIdOrderByOrderIndexAsc(unit.getId()).forEach(lesson -> lesson.setDeletedAt(now));
        unit.setDeletedAt(now);
    }

    /** The database keeps microseconds; the times must match exactly to restore a whole section. */
    private static Instant trashTime() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    Lesson lesson(UUID lessonId) {
        return lessonRepo.findById(lessonId)
                .filter(lesson -> catalog.find(lesson.getCourse().getId()).isPresent())
                .orElseThrow(() -> new NotFoundException("Lesson not found."));
    }

    /** For students: a draft doesn't exist yet. */
    Lesson publishedLesson(UUID lessonId) {
        Lesson lesson = lesson(lessonId);
        if (lesson.isDraft()) throw new NotFoundException("Lesson not found.");
        return lesson;
    }

    Section section(UUID sectionId) {
        return sectionRepo.findById(sectionId).orElseThrow(() -> new NotFoundException("Section not found."));
    }

    Unit unit(UUID unitId) {
        return unitRepo.findById(unitId).orElseThrow(() -> new NotFoundException("Unit not found."));
    }

    private static void apply(Lesson lesson, LessonRequest request) {
        lesson.setTitle(request.title().trim());
        lesson.setVideoLink(blankToNull(request.videoLink()));
        lesson.setDurationMinutes(request.durationMinutes());
        lesson.setFreePreview(Boolean.TRUE.equals(request.freePreview()));
        if (request.draft() != null) lesson.setDraft(request.draft());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
