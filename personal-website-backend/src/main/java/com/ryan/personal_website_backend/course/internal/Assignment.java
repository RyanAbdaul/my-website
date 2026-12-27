package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * A task attached to a lesson. Students submit code; the model {@code solution} is only
 * shown to a student after one of their submissions has been reviewed.
 */
@Entity
@Table(name = "assignments")
@Getter
@Setter
@NoArgsConstructor
class Assignment implements Positioned {

    /** How hard it is; decides which monsters the student fights. */
    enum Level { EASY, MEDIUM, HARD }

    @Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @Column(nullable = false)
    private String title;

    /** Markdown: the task, usually a numbered list of steps. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String instructions;

    @ElementCollection
    @CollectionTable(name = "assignment_examples", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "order_index")
    private List<AssignmentExample> examples = new ArrayList<>();

    /** How a submitted answer is checked by running it. None: it is only reviewed by hand. */
    @ElementCollection
    @CollectionTable(name = "assignment_checks", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "order_index")
    private List<AssignmentCheck> checks = new ArrayList<>();

    /** Editor language: java, python, sql, javascript, typescript, html, css or text. */
    @Column(nullable = false, length = 32)
    private String language;

    @Column(name = "starter_code", columnDefinition = "TEXT")
    private String starterCode;

    @Column(columnDefinition = "TEXT")
    private String solution;

    @Column(name = "solution_explanation", columnDefinition = "TEXT")
    private String solutionExplanation;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    /** Written at the start of the title: "[Hard] Design a Todo API". Without it, easy. */
    Level level() {
        String start = title.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(Level.values()).filter(level -> start.startsWith("[" + level + "]")).findFirst().orElse(Level.EASY);
    }
}
