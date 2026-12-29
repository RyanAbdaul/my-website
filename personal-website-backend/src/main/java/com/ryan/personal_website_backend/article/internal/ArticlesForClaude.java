package com.ryan.personal_website_backend.article.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** What Claude can do with articles. */
@Component
@Validated
@RequiredArgsConstructor
class ArticlesForClaude {

    private static final String LINK = "^$|^https?://\\S+$";

    record ArticleRow(UUID id, String title, String status, Instant date, List<String> tags) {
    }

    /** {@code page}: where it is on the site; a draft only opens for the admin. */
    record ArticleText(UUID id, String title, String status, String content, List<String> tags, String videoUrl, UUID courseId, String page) {
    }

    private final ArticleService articles;

    @McpTool(name = "list_articles", title = "List the articles", description = "All articles with their status, newest first, without their text.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public List<ArticleRow> list() {
        return articles.getArticlesForAdmin().stream().map(a -> new ArticleRow(a.getId(), a.getTitle(), status(a), a.getCreateTime() == null ? null : a.getCreateTime().toInstant(), a.getTags())).toList();
    }

    @McpTool(name = "get_article", title = "Read an article", description = "One article with its whole text in Markdown.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    @Transactional(readOnly = true)
    public ArticleText get(@McpToolParam(description = "Id of the article") UUID articleId) {
        ResponseArticleDTO article = articles.getArticleById(articleId, true);
        ActivityNote.about(article.getTitle());
        return text(article);
    }

    @McpTool(name = "create_article", title = "Write an article", description = "Saves a new article as a draft. Visitors see it only after publish_article.",
            annotations = @McpTool.McpAnnotations(destructiveHint = false, openWorldHint = false))
    @Transactional
    public ArticleText create(
            @McpToolParam(description = "Title") @NotBlank @Size(max = 255) String title,
            @McpToolParam(description = "The text, in Markdown") @NotBlank String content,
            @McpToolParam(description = "Tags; use existing ones where they fit", required = false) List<String> tags,
            @McpToolParam(description = "YouTube link, when the article is Ryan's thoughts about a video", required = false) @Size(max = 500) @Pattern(regexp = LINK, message = "must be a full link") String videoUrl,
            @McpToolParam(description = "Id of the course it belongs to", required = false) UUID courseId) {
        if (articles.getArticlesForAdmin().stream().anyMatch(a -> a.getTitle().equalsIgnoreCase(title.trim()))) {
            throw new ConflictException("There is already an article with this title.");
        }
        CreateArticleDTO dto = new CreateArticleDTO();
        dto.setTitle(title.trim());
        dto.setContent(content);
        dto.setTags(tags);
        dto.setVideoUrl(videoUrl);
        dto.setCourseId(courseId);
        dto.setDraft(true);
        return text(articles.createArticle(dto));
    }

    @McpTool(name = "update_article", title = "Edit an article", description = "Changes only what is given; the rest stays. A published article changes for visitors right away.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public ArticleText update(
            @McpToolParam(description = "Id of the article") UUID articleId,
            @McpToolParam(description = "New title", required = false) @Size(min = 1, max = 255) String title,
            @McpToolParam(description = "The whole new text, in Markdown", required = false) @Size(min = 1) String content,
            @McpToolParam(description = "All its tags; replaces the present ones", required = false) List<String> tags,
            @McpToolParam(description = "YouTube link; empty text removes it", required = false) @Size(max = 500) @Pattern(regexp = LINK, message = "must be a full link") String videoUrl) {
        UpdateArticleDTO dto = asItIs(articleId);
        if (title != null) dto.setTitle(title.trim());
        if (content != null) dto.setContent(content);
        if (tags != null) dto.setTags(tags);
        if (videoUrl != null) dto.setVideoUrl(videoUrl);
        return text(articles.updateArticle(articleId, dto));
    }

    @McpTool(name = "publish_article", title = "Publish an article", description = "Shows a draft to visitors. The first time, it is also posted on LinkedIn when Ryan's account is connected, "
            + "which can't be undone from here: show Ryan the final text and ask once before you call this.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = true))
    @Transactional
    public ArticleText publish(@McpToolParam(description = "Id of the article") UUID articleId) {
        return setDraft(articleId, false);
    }

    @McpTool(name = "hide_article", title = "Hide an article", description = "Turns a published article back into a draft, so visitors don't see it. A post on LinkedIn stays.",
            annotations = @McpTool.McpAnnotations(idempotentHint = true, openWorldHint = false))
    @Transactional
    public ArticleText hide(@McpToolParam(description = "Id of the article") UUID articleId) {
        return setDraft(articleId, true);
    }

    private ArticleText setDraft(UUID articleId, boolean draft) {
        UpdateArticleDTO dto = asItIs(articleId);
        dto.setDraft(draft);
        return text(articles.updateArticle(articleId, dto));
    }

    /** An update replaces every field, so it starts from what is there. */
    private UpdateArticleDTO asItIs(UUID articleId) {
        ResponseArticleDTO now = articles.getArticleById(articleId, true);
        UpdateArticleDTO dto = new UpdateArticleDTO();
        dto.setTitle(now.getTitle());
        dto.setContent(now.getContent());
        dto.setTags(now.getTags());
        dto.setVideoUrl(video(now));
        dto.setCourseId(now.getCourseId());
        return dto;
    }

    private static ArticleText text(ResponseArticleDTO a) {
        return new ArticleText(a.getId(), a.getTitle(), status(a), a.getContent(), a.getTags(), video(a), a.getCourseId(), "/articles/" + a.getId());
    }

    private static String video(ResponseArticleDTO a) {
        return a.getYoutubeId() == null ? null : "https://www.youtube.com/watch?v=" + a.getYoutubeId();
    }

    private static String status(ResponseArticleDTO a) {
        return a.isDraft() ? "DRAFT" : "PUBLISHED";
    }
}
