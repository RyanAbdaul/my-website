package com.ryan.personal_website_backend.article.internal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class CreateArticleDTO {

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Content is required")
    private String content;

    private List<String> tags;

    /** A YouTube link makes it a video reflection. */
    @Size(max = 500)
    private String videoUrl;

    private UUID courseId;

    /** Null publishes it straight away. */
    private Boolean draft;
}
