package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.shared.Localized;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record ShortResponse(UUID id, String youtubeId, @Localized String title, List<String> tags, CourseLink course,
                     Instant publishedAt, long commentCount, boolean draft) {
}

record CourseLink(UUID id, @Localized String title) {
}

record TagResponse(String tag, long count) {
}

/** Admin create/update. {@code url} must be a YouTube link (shorts, youtu.be, watch or embed). */
record ShortRequest(
        @NotBlank(message = "Paste the YouTube Shorts link.") @Size(max = 500) String url,
        @NotBlank(message = "Give the short a title.") @Size(max = 255) String title,
        List<String> tags,
        UUID courseId,
        Instant publishedAt,
        /** Null keeps it as it is; new shorts without it are published. */
        Boolean draft) {
}

record CommentRequest(
        @NotBlank(message = "Write a comment first.")
        @Size(max = 1000, message = "Comments can be at most 1000 characters.") String body) {
}

record CommentResponse(UUID id, UUID shortId, String authorName, String body, Instant createdAt) {
}

/** The admin also sees the author's email (to recognise spam accounts). */
record AdminCommentResponse(UUID id, UUID shortId, String authorName, String authorEmail, String body,
                            Instant createdAt) {
}
