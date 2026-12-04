package com.ryan.personal_website_backend.article;

import java.util.List;
import java.util.UUID;

public record ArticleSnapshot(UUID id, String title, String content, List<String> tags) {
}
