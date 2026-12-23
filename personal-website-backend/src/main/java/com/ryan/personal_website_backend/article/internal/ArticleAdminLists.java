package com.ryan.personal_website_backend.article.internal;

import com.ryan.personal_website_backend.shared.JdbcTrashBin;
import com.ryan.personal_website_backend.shared.PinSource;
import com.ryan.personal_website_backend.shared.TodayItem;
import com.ryan.personal_website_backend.shared.TodaySource;
import com.ryan.personal_website_backend.shared.TrashBin;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Articles in the admin's shared lists: drafts to finish, the trash, and pins. */
@Component
@RequiredArgsConstructor
class ArticleAdminLists implements TodaySource, PinSource {

    private final ArticleRepo articles;

    @Bean
    static TrashBin articleTrash(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "article", "articles");
    }

    @Override
    public List<TodayItem> today() {
        return articles.findByDraftTrueOrderByCreateTimeAsc(PageRequest.of(0, LIMIT)).stream().map(a -> new TodayItem(
                a.getYoutubeId() == null ? "DRAFT_ARTICLE" : "DRAFT_REFLECTION", a.getTitle(), null,
                a.getCreateTime().toInstant(), null, "/admin/articles/" + a.getId())).toList();
    }

    @Override
    public String pinKind() {
        return "ARTICLE";
    }

    @Override
    public Map<UUID, Target> findPublic(Collection<UUID> ids) {
        return articles.findAllById(ids).stream().filter(a -> !a.isDraft()).collect(Collectors.toMap(Article::getId,
                a -> new Target(a.getTitle(), (a.getYoutubeId() == null ? "/articles/" : "/videos/") + a.getId())));
    }
}
