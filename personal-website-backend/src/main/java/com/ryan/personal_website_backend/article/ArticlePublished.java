package com.ryan.personal_website_backend.article;

import java.util.UUID;

/** Published after a new article has been committed. */
public record ArticlePublished(UUID articleId) {
}
