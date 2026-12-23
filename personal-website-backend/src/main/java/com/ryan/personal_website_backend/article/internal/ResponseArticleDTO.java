package com.ryan.personal_website_backend.article.internal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
@Builder
public class ResponseArticleDTO {
    private UUID id;
    private String title;
    private String content;
    /** When it was published; for a draft, when it was started. */
    private Timestamp createTime;
    private List<String> tags;
    private boolean draft;
    private String youtubeId;
    private UUID courseId;
    /** Null when visitors can't open the course. */
    private String courseTitle;
}
