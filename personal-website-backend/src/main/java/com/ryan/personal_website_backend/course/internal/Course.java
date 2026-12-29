package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "courses")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    @CreationTimestamp
    @Column(name = "created_time", updatable = false)
    private Timestamp createTime;

    @Column(name = "thumbnail_link")
    private String thumbnailLink;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CourseStatus status = CourseStatus.ACTIVE;

    /** Set while the item waits in the trash; such rows are invisible to every query on this entity. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    /** This many videos from the start are free to watch; see {@link CurriculumService}. */
    @Column(name = "free_lessons", nullable = false)
    private int freeLessons = 3;

    /** The boss at the end of the course, by its id in the site's catalogue. Null: the site picks one. */
    private String boss;

    /** The colour of the course on the map of a path. Null: by its place in the path. */
    @Column(name = "map_scene")
    private String mapScene;

    /** Free even in a paid path. Only means something without a price; see {@link CoursePrices}. */
    @Column(name = "always_free", nullable = false)
    private boolean alwaysFree;

    /** Whether it can be bought alone. */
    boolean hasPrice() {
        return price.signum() > 0;
    }
}
