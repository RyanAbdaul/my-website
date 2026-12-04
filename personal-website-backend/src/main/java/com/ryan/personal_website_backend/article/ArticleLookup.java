package com.ryan.personal_website_backend.article;

import java.util.Optional;
import java.util.UUID;

public interface ArticleLookup {

    Optional<ArticleSnapshot> find(UUID articleId);
}
