package com.ryan.personal_website_backend.feed.internal;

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

/** Shorts in the admin's shared lists: drafts to finish, the trash, and pins. */
@Component
@RequiredArgsConstructor
class FeedAdminLists implements TodaySource, PinSource {

    private final ShortVideoRepo shorts;

    @Bean
    static TrashBin shortTrash(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "short", "shorts");
    }

    @Override
    public List<TodayItem> today() {
        return shorts.findByDraftTrueOrderByCreatedAtAsc(PageRequest.of(0, LIMIT)).stream().map(s -> new TodayItem(
                "DRAFT_SHORT", s.getTitle(), null, s.getCreatedAt(), null, "/admin/feeds?edit=" + s.getId())).toList();
    }

    @Override
    public String pinKind() {
        return "SHORT";
    }

    @Override
    public Map<UUID, Target> findPublic(Collection<UUID> ids) {
        return shorts.findAllById(ids).stream().filter(s -> !s.isDraft())
                .collect(Collectors.toMap(ShortVideo::getId, s -> new Target(s.getTitle(), "/feeds/" + s.getId())));
    }
}
