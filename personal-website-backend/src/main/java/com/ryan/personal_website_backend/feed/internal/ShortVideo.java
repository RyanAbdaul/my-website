package com.ryan.personal_website_backend.feed.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** One YouTube Short shown in the feed. */
@Entity
@Table(name = "shorts")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
class ShortVideo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "youtube_id", nullable = false, unique = true, length = 32)
    private String youtubeId;

    @Column(nullable = false)
    private String title;

    /** Related course (nullable; the database clears it when the course is deleted). */
    @Column(name = "course_id")
    private UUID courseId;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "short_tags", joinColumns = @JoinColumn(name = "short_id"))
    @Column(name = "tag", nullable = false, length = 64)
    @BatchSize(size = 50)
    private Set<String> tags = new LinkedHashSet<>();

    /** Only the admin sees drafts. */
    @Column(nullable = false)
    private boolean draft;

    /** Set while the item waits in the trash; such rows are invisible to every query on this entity. */
    @Column(name = "deleted_at")
    private Instant deletedAt;
}
