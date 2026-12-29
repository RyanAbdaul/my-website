package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Several courses in an order. */
@Entity
@Table(name = "paths")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
class CoursePath {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PathStatus status = PathStatus.DRAFT;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    /** Set while it waits in the trash. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    /**
     * Ids and not courses: a course in the trash is invisible to JPA, and an ordered list of courses would have a hole
     * where it was. The service looks the ids up and leaves out what it doesn't find.
     */
    @ElementCollection
    @CollectionTable(name = "path_courses", joinColumns = @JoinColumn(name = "path_id"))
    @OrderColumn(name = "order_index")
    @Column(name = "course_id", nullable = false)
    private List<UUID> courseIds = new ArrayList<>();

    /** A course that was deleted for good leaves a gap in the numbers, which Hibernate shows as null. */
    List<UUID> courses() {
        return courseIds.stream().filter(Objects::nonNull).toList();
    }
}
