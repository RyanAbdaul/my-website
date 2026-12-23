package com.ryan.personal_website_backend.event.internal;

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

/** Events in the admin's shared lists: drafts to finish, the trash, and pins. */
@Component
@RequiredArgsConstructor
class EventAdminLists implements TodaySource, PinSource {

    private final EventRepo events;

    @Bean
    static TrashBin eventTrash(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "event", "events");
    }

    @Override
    public List<TodayItem> today() {
        return events.findByDraftTrueOrderByCreatedAtAsc(PageRequest.of(0, LIMIT)).stream().map(e -> new TodayItem(
                "DRAFT_EVENT", e.getTitle(), null, e.getCreatedAt(), null, "/admin/events/" + e.getId())).toList();
    }

    @Override
    public String pinKind() {
        return "EVENT";
    }

    @Override
    public Map<UUID, Target> findPublic(Collection<UUID> ids) {
        return events.findAllById(ids).stream().filter(e -> !e.isDraft())
                .collect(Collectors.toMap(Event::getId, e -> new Target(e.getTitle(), "/events/" + e.getId())));
    }
}
