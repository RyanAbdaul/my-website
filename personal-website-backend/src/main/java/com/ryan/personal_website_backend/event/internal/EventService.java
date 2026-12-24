package com.ryan.personal_website_backend.event.internal;

import com.ryan.personal_website_backend.shared.Localized;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.WebLink;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * @param startsAtCairo the same moment on a clock in Cairo, which is how events are announced and edited
 * @param joinUrl       only for students who signed up, and the admin
 */
record EventView(UUID id, @Localized String title, @Localized String description, Instant startsAt, LocalDateTime startsAtCairo, Instant endsAt,
                 int durationMinutes, Integer capacity, long signups, boolean signedUp, boolean cancelled, boolean draft,
                 String joinUrl, String recordingUrl) {
}

record EventGuest(UUID studentId, String name, String email, Instant signedUpAt, boolean reminded) {
}

/** {@code remindersReady} is false until the server can send email. */
record AdminEventDetail(EventView event, List<EventGuest> guests, boolean remindersReady) {
}

record EventRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 20_000) String description,
        @NotNull LocalDateTime startsAtCairo,
        @NotNull @Min(5) @Max(1440) Integer durationMinutes,
        @Size(max = 500) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String joinUrl,
        @Size(max = 500) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String recordingUrl,
        @Min(1) @Max(100_000) Integer capacity,
        boolean draft,
        boolean cancelled
) {
}

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class EventService {

    static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");

    private final EventRepo events;
    private final StudentDirectory students;
    private final JdbcTemplate jdbc;

    /** Latest date first. {@code studentId} is null for visitors who aren't signed in. */
    List<EventView> list(UUID studentId, boolean admin) {
        Map<UUID, Long> counts = new HashMap<>();
        jdbc.query("SELECT event_id, COUNT(*) FROM event_signups GROUP BY event_id", row -> {
            counts.put(row.getObject(1, UUID.class), row.getLong(2));
        });
        Set<UUID> mine = studentId == null ? Set.of()
                : new HashSet<>(jdbc.queryForList("SELECT event_id FROM event_signups WHERE student_id = ?", UUID.class, studentId));
        return events.findAllByOrderByStartsAtDesc().stream().filter(event -> admin || !event.isDraft())
                .map(event -> view(event, counts.getOrDefault(event.getId(), 0L), mine.contains(event.getId()), admin)).toList();
    }

    EventView get(UUID id, UUID studentId, boolean admin) {
        Event event = events.findById(id).filter(found -> admin || !found.isDraft()).orElseThrow(EventService::notFound);
        return view(event, signups(id), studentId != null && signedUp(id, studentId), admin);
    }

    @Transactional
    EventView signUp(UUID id, UUID studentId) {
        Event event = events.lock(id).filter(found -> !found.isDraft()).orElseThrow(EventService::notFound);
        ActivityNote.about(event.getTitle());
        if (event.isCancelled()) throw new ConflictException("This event was cancelled.");
        if (event.endsAt().isBefore(Instant.now())) throw new ConflictException("This event is over.");
        if (!signedUp(id, studentId)) {
            if (event.getCapacity() != null && signups(id) >= event.getCapacity()) throw new ConflictException("This event is full.");
            jdbc.update("INSERT INTO event_signups (event_id, student_id) VALUES (?, ?)", id, studentId);
        }
        return view(event, signups(id), true, false);
    }

    @Transactional
    EventView leave(UUID id, UUID studentId) {
        jdbc.update("DELETE FROM event_signups WHERE event_id = ? AND student_id = ?", id, studentId);
        return get(id, studentId, false);
    }

    // ------------------------------------------------------------ admin

    @Transactional
    UUID save(UUID id, EventRequest request) {
        Event event = id == null ? new Event() : events.findById(id).orElseThrow(EventService::notFound);
        Instant startsAt = request.startsAtCairo().atZone(CAIRO).toInstant();
        if (id != null && !startsAt.equals(event.getStartsAt())) {
            // Moved: whoever was already reminded has to hear about the new time.
            jdbc.update("UPDATE event_signups SET reminded_at = NULL WHERE event_id = ?", id);
        }
        event.setTitle(request.title().trim());
        event.setDescription(blankToNull(request.description()));
        event.setStartsAt(startsAt);
        event.setDurationMinutes(request.durationMinutes());
        event.setJoinUrl(blankToNull(request.joinUrl()));
        event.setRecordingUrl(blankToNull(request.recordingUrl()));
        event.setCapacity(request.capacity());
        event.setDraft(request.draft());
        event.setCancelled(request.cancelled());
        ActivityNote.about(event.getTitle());
        return events.save(event).getId();
    }

    @Transactional
    void delete(UUID id) {
        Event event = events.findById(id).orElseThrow(EventService::notFound);
        event.setDeletedAt(Instant.now());
        ActivityNote.about(event.getTitle());
    }

    List<EventGuest> guests(UUID id) {
        record Row(UUID studentId, Instant at, boolean reminded) {
        }
        List<Row> rows = jdbc.query("SELECT student_id, created_at, reminded_at FROM event_signups WHERE event_id = ? ORDER BY created_at",
                (row, n) -> new Row(row.getObject(1, UUID.class), row.getTimestamp(2).toInstant(), row.getTimestamp(3) != null), id);
        Map<UUID, StudentRef> found = students.findAllById(rows.stream().map(Row::studentId).toList());
        return rows.stream().filter(row -> found.containsKey(row.studentId())).map(row -> {
            StudentRef student = found.get(row.studentId());
            return new EventGuest(student.id(), student.name(), student.email(), row.at(), row.reminded());
        }).toList();
    }

    // ------------------------------------------------------------ helpers

    private long signups(UUID id) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM event_signups WHERE event_id = ?", Long.class, id);
        return count == null ? 0 : count;
    }

    private boolean signedUp(UUID id, UUID studentId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM event_signups WHERE event_id = ? AND student_id = ?)", Boolean.class, id, studentId));
    }

    private static EventView view(Event e, long signups, boolean signedUp, boolean admin) {
        return new EventView(e.getId(), e.getTitle(), e.getDescription(), e.getStartsAt(), LocalDateTime.ofInstant(e.getStartsAt(), CAIRO),
                e.endsAt(), e.getDurationMinutes(), e.getCapacity(), signups, signedUp, e.isCancelled(), e.isDraft(),
                admin || signedUp ? e.getJoinUrl() : null, e.getRecordingUrl());
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Event not found.");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
