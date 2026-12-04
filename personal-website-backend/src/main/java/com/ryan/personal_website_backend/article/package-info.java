/**
 * Articles and tags (the blog). Announces new articles with {@link com.ryan.personal_website_backend.article.ArticlePublished}
 * so other modules (LinkedIn) can react without the article module knowing about them.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Articles")
package com.ryan.personal_website_backend.article;
