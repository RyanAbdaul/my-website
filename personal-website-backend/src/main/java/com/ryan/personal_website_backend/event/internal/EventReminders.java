package com.ryan.personal_website_backend.event.internal;

import com.ryan.personal_website_backend.shared.SiteMailer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** One email to everyone who signed up, an hour before the event. */
@Component
@RequiredArgsConstructor
class EventReminders {

    private static final Logger log = LoggerFactory.getLogger(EventReminders.class);
    private static final Duration BEFORE = Duration.ofHours(1);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(EventService.CAIRO);

    private final JdbcTemplate jdbc;
    private final SiteMailer mailer;

    @Value("${app.public-site-url}")
    private String siteUrl;

    private record Reminder(UUID eventId, UUID studentId, String email, String title, Instant startsAt) {
    }

    /** An email that fails is tried again on the next round, until the event starts. */
    @Scheduled(fixedDelay = 5 * 60_000, initialDelay = 60_000)
    void send() {
        if (!mailer.configured()) return;
        Instant now = Instant.now();
        List<Reminder> due = jdbc.query("""
                SELECT e.id, s.id, u.email, e.title, e.starts_at
                FROM event_signups g JOIN events e ON e.id = g.event_id
                JOIN students s ON s.id = g.student_id JOIN users u ON u.id = s.user_id
                WHERE g.reminded_at IS NULL AND e.starts_at > ? AND e.starts_at <= ?
                  AND e.deleted_at IS NULL AND NOT e.draft AND NOT e.cancelled""",
                (row, n) -> new Reminder(row.getObject(1, UUID.class), row.getObject(2, UUID.class), row.getString(3), row.getString(4), row.getTimestamp(5).toInstant()),
                Timestamp.from(now), Timestamp.from(now.plus(BEFORE)));
        for (Reminder reminder : due) {
            try {
                mailer.send(reminder.email(), "Today at " + TIME.format(reminder.startsAt()) + ": " + reminder.title(), text(reminder));
                jdbc.update("UPDATE event_signups SET reminded_at = now() WHERE event_id = ? AND student_id = ?", reminder.eventId(), reminder.studentId());
            } catch (MailException failure) {
                log.error("Could not send an event reminder", failure);
            }
        }
    }

    /** In both languages, because the site doesn't know which one a student reads. */
    private String text(Reminder reminder) {
        String link = siteUrl.replaceAll("/+$", "") + "/events/" + reminder.eventId();
        String time = TIME.format(reminder.startsAt());
        return """
                %1$s starts at %2$s, Cairo time.
                Open the event page to join: %3$s

                %1$s
                يبدأ الساعة %2$s بتوقيت القاهرة.
                افتح صفحة الحدث للانضمام: %3$s

                BashMobarmeg Academy
                """.formatted(reminder.title(), time, link);
    }
}
