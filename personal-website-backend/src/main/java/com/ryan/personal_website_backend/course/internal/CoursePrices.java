package com.ryan.personal_website_backend.course.internal;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Whether a course is free. The price of a course is what it costs alone. A course without one is free, unless it is in
 * a paid path: then it is sold only with the path, until the admin gives it a price or keeps it free.
 */
@Component
@RequiredArgsConstructor
class CoursePrices {

    /** A draft, or a path that comes soon, can't be bought, so it must not close a course either. */
    private static final List<PathStatus> OPEN = Arrays.stream(PathStatus.values()).filter(PathStatus::mapOpen).toList();

    private final CoursePathRepo paths;

    /** Ask once and use it for a whole list of courses. */
    Set<UUID> inPaidPaths() {
        return Set.copyOf(paths.coursesOfPaidPaths(PathKind.PATH, OPEN));
    }

    boolean isFree(Course course) {
        return isFree(course, course.hasPrice() || course.isAlwaysFree() ? Set.of() : inPaidPaths());
    }

    static boolean isFree(Course course, Set<UUID> inPaidPaths) {
        return !course.hasPrice() && (course.isAlwaysFree() || !inPaidPaths.contains(course.getId()));
    }

    /** What these courses cost one by one. Null when one of them can't be bought alone, so there is no such sum. */
    static BigDecimal oneByOne(Collection<Course> courses, Set<UUID> inPaidPaths) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Course course : courses) {
            if (!course.hasPrice() && !isFree(course, inPaidPaths)) return null;
            sum = sum.add(course.getPrice());
        }
        return sum;
    }
}
