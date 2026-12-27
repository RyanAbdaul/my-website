package com.ryan.personal_website_backend.course.internal;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Size;

/**
 * One run of an answer. The model solution runs the same way, and what it gives is what the answer must give.
 * All three empty is fine too: the program just runs, and what it prints is compared. Empty is never null here, because
 * Hibernate takes a row of only nulls for no row at all.
 *
 * @param before runs first: sample files, tables, or the values the task gives
 * @param typed  what the user types, one line for each question
 * @param after  calls to the student's functions, or a query; then only what this gives is compared
 */
@Embeddable
record AssignmentCheck(
        @Column(name = "before_code", nullable = false, columnDefinition = "TEXT") @JsonProperty("before") @Size(max = 20_000) String before,
        @Column(nullable = false, columnDefinition = "TEXT") @Size(max = 4000) String typed,
        @Column(name = "after_code", nullable = false, columnDefinition = "TEXT") @JsonProperty("after") @Size(max = 20_000) String after
) {
    AssignmentCheck {
        before = orEmpty(before);
        typed = orEmpty(typed);
        after = orEmpty(after);
    }

    private static String orEmpty(String text) {
        return text == null || text.isBlank() ? "" : text;
    }
}
