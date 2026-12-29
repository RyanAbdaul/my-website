package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.course.CourseSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CourseMatcherTest {

    private static final List<CourseSummary> COURSES = courses("Java for Beginners", "Python for Beginners",
            "JavaScript Basics", "Relational Databases with PostgreSQL (English)", "Relational Databases with PostgreSQL (Arabic)",
            "Spring Boot & Hibernate for Beginners", "FastAPI for Beginners");

    @Test
    void matchesTagsToWordsInTheTitle() {
        assertThat(match("cython", "performance", "python")).isEqualTo("Python for Beginners");
        assertThat(match("spring")).isEqualTo("Spring Boot & Hibernate for Beginners");
        assertThat(match("spring-boot")).isEqualTo("Spring Boot & Hibernate for Beginners");
    }

    @Test
    void javaIsNotJavascript() {
        assertThat(match("java")).isEqualTo("Java for Beginners");
        assertThat(match("javascript")).isEqualTo("JavaScript Basics");
    }

    /** The shorts are in Arabic, so of two equal courses the Arabic one fits better. */
    @Test
    void understandsPluralsAndSqlAndPrefersTheArabicCourse() {
        assertThat(match("sql")).isEqualTo("Relational Databases with PostgreSQL (Arabic)");
        assertThat(match("database")).isEqualTo("Relational Databases with PostgreSQL (Arabic)");
    }

    @Test
    void generalTagsAndUnknownTopicsMatchNothing() {
        assertThat(match("beginners", "programming", "fun")).isNull();
        assertThat(match("docker")).isNull();
        assertThat(match()).isNull();
    }

    @Test
    void coursesThatAreNotOpenAreIgnored() {
        var draft = new CourseSummary(UUID.randomUUID(), "Docker", BigDecimal.ZERO, null, false, false, true);
        assertThat(CourseMatcher.bestMatch(Set.of("docker"), List.of(draft))).isEmpty();
    }

    private static String match(String... tags) {
        return CourseMatcher.bestMatch(Set.of(tags), COURSES).map(CourseSummary::title).orElse(null);
    }

    private static List<CourseSummary> courses(String... titles) {
        return Arrays.stream(titles).map(t -> new CourseSummary(UUID.randomUUID(), t, BigDecimal.ZERO, null, true, true, true)).toList();
    }
}
