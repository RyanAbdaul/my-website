package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.course.CourseSummary;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Finds the open course that fits a short's tags, for shorts the admin didn't link to a course. */
final class CourseMatcher {

    /** Tags about the audience or mood, not the topic. "beginners" would match nearly every course. */
    private static final Set<String> GENERAL = Set.of("beginner", "beginners", "programming", "coding", "code", "course",
            "courses", "learn", "learning", "basics", "tips", "tip", "fun", "for", "with", "and", "in", "the", "from");

    private CourseMatcher() {
    }

    static Optional<CourseSummary> bestMatch(Collection<String> tags, Collection<CourseSummary> courses) {
        List<String> topics = tags.stream().flatMap(tag -> words(tag).stream()).distinct()
                .filter(word -> !GENERAL.contains(word)).toList();
        return courses.stream()
                .filter(CourseSummary::purchasable)
                .filter(course -> score(topics, course) > 0)
                .max(Comparator.<CourseSummary>comparingLong(course -> score(topics, course))
                        // The shorts are in Arabic, so an Arabic course wins a tie.
                        .thenComparing(CourseMatcher::isArabic)
                        .thenComparing(CourseSummary::title, Comparator.reverseOrder()));
    }

    private static long score(List<String> topics, CourseSummary course) {
        List<String> title = words(course.title());
        return topics.stream().filter(topic -> title.stream().anyMatch(word -> sameTopic(topic, word))).count();
    }

    /** database ~ databases, sql ~ postgresql, api ~ fastapi; but java is not javascript. */
    private static boolean sameTopic(String topic, String word) {
        return word.equals(topic) || word.equals(topic + "s") || (topic.length() >= 3 && word.endsWith(topic));
    }

    private static boolean isArabic(CourseSummary course) {
        return words(course.title()).contains("arabic") || course.title().codePoints()
                .anyMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.ARABIC);
    }

    private static List<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}+#]+")).filter(word -> !word.isEmpty()).toList();
    }
}
