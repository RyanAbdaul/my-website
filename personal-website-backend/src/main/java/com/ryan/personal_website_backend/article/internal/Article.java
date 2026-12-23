package com.ryan.personal_website_backend.article.internal;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "articles")
@SQLRestriction("deleted_at IS NULL")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Article {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String title;

    @Column
    private String content;

    @CreationTimestamp
    @Column(name = "created_time", updatable = false)
    private Timestamp createTime;

    @ManyToMany
    @JoinTable(
            name = "article_tag",
            joinColumns = @JoinColumn(name = "article_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private List<Tag> tags;

    /** Only the admin sees drafts. */
    @Column(nullable = false)
    private boolean draft;

    /** The first time it went public; null until then. */
    @Column(name = "published_at")
    private Timestamp publishedAt;

    /** Set for a video reflection: an article about one of the owner's YouTube videos. */
    @Column(name = "youtube_id")
    private String youtubeId;

    @Column(name = "course_id")
    private UUID courseId;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
