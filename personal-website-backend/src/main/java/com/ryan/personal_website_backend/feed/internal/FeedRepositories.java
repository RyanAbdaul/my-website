package com.ryan.personal_website_backend.feed.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface ShortVideoRepo extends JpaRepository<ShortVideo, UUID> {

    boolean existsByYoutubeId(String youtubeId);

    boolean existsByYoutubeIdAndIdNot(String youtubeId, UUID id);

    @Query(value = "SELECT s FROM ShortVideo s WHERE s.draft = false ORDER BY s.publishedAt DESC, s.id DESC",
            countQuery = "SELECT COUNT(s) FROM ShortVideo s WHERE s.draft = false")
    Page<ShortVideo> newestFirst(Pageable pageable);

    List<ShortVideo> findByDraftTrueOrderByCreatedAtAsc(Pageable pageable);

    /** Shorts carrying at least one of the given tags, newest first. */
    @Query(value = """
            SELECT s FROM ShortVideo s
            WHERE s.draft = false AND s.id IN (SELECT s2.id FROM ShortVideo s2 JOIN s2.tags t WHERE t IN :tags)
            ORDER BY s.publishedAt DESC, s.id DESC
            """,
            countQuery = """
            SELECT COUNT(s) FROM ShortVideo s
            WHERE s.draft = false AND s.id IN (SELECT s2.id FROM ShortVideo s2 JOIN s2.tags t WHERE t IN :tags)
            """)
    Page<ShortVideo> newestFirstWithAnyTag(@Param("tags") Collection<String> tags, Pageable pageable);

    @Query(value = """
            SELECT s FROM ShortVideo s
            WHERE LOWER(s.title) LIKE CONCAT('%', :q, '%')
            ORDER BY s.publishedAt DESC, s.id DESC
            """,
            countQuery = "SELECT COUNT(s) FROM ShortVideo s WHERE LOWER(s.title) LIKE CONCAT('%', :q, '%')")
    Page<ShortVideo> searchByTitle(@Param("q") String lowerCaseQuery, Pageable pageable);

    /** Every tag in use with how many shorts carry it, most used first. */
    @Query("""
            SELECT t AS tag, COUNT(s) AS count FROM ShortVideo s JOIN s.tags t WHERE s.draft = false
            GROUP BY t ORDER BY COUNT(s) DESC, t ASC
            """)
    List<TagCount> tagCounts();

    interface TagCount {
        String getTag();

        long getCount();
    }
}

interface ShortCommentRepo extends JpaRepository<ShortComment, UUID> {

    Page<ShortComment> findByShortIdOrderByCreatedAtDesc(UUID shortId, Pageable pageable);

    @Query("SELECT c.shortId AS shortId, COUNT(c) AS count FROM ShortComment c WHERE c.shortId IN :ids GROUP BY c.shortId")
    List<CommentCount> countByShortIds(@Param("ids") Collection<UUID> shortIds);

    interface CommentCount {
        UUID getShortId();

        long getCount();
    }
}
