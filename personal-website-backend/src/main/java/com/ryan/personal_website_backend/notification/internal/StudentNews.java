package com.ryan.personal_website_backend.notification.internal;

import com.ryan.personal_website_backend.course.AssignmentReviewed;
import com.ryan.personal_website_backend.course.ProjectReviewed;
import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.payment.PaymentReviewed;
import com.ryan.personal_website_backend.payment.PaymentStatus;
import com.ryan.personal_website_backend.shared.Localized;
import com.ryan.personal_website_backend.shared.SiteMailer;
import com.ryan.personal_website_backend.shared.Translations;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** What can happen to a student, and how an email says it. The site has its own words for each, in the visitor's language. */
enum NewsKind {
    ANSWER_APPROVED("Your answer to \"%s\" was approved.", "إجابتك على \"%s\" اتقبلت."),
    ANSWER_NEEDS_WORK("Your answer to \"%s\" needs a little more work. The feedback is waiting for you.", "إجابتك على \"%s\" محتاجة شوية شغل كمان. هتلاقي التعليق مستنيك."),
    PROJECT_APPROVED("Your project \"%s\" was approved. Come and see its boss fall!", "مشروعك \"%s\" اتقبل. تعالى شوف الزعيم وهو بيقع!"),
    PROJECT_NEEDS_WORK("Your project \"%s\" needs a little more work. The feedback is waiting for you.", "مشروعك \"%s\" محتاج شوية شغل كمان. هتلاقي التعليق مستنيك."),
    PAYMENT_APPROVED("Your payment arrived, and \"%s\" is open for you.", "الفلوس وصلت، و\"%s\" اتفتح لك."),
    PAYMENT_REJECTED("Your payment for \"%s\" wasn't accepted. The page says why.", "الدفعة بتاعة \"%s\" ماتقبلتش. هتلاقي السبب في الصفحة."),
    PAYMENT_REFUNDED("Your money for \"%s\" was sent back to you.", "فلوس \"%s\" رجعت لك.");

    final String english;
    final String arabic;

    NewsKind(String english, String arabic) {
        this.english = english;
        this.arabic = arabic;
    }
}

record NewsItem(UUID id, NewsKind kind, @Localized String subject, String link, boolean read, Instant createdAt) {
}

record NewsResponse(long unread, List<NewsItem> items) {
}

/** Tells students that a review or a payment decision came in: on the site right away, and by email if they don't see it there. */
@Service
@RequiredArgsConstructor
class StudentNews {

    private static final Logger log = LoggerFactory.getLogger(StudentNews.class);
    private static final int SHOWN = 20;
    /** Reviews are often written one after the other; they wait this long for each other and leave as one email. */
    private static final Duration GATHER = Duration.ofMinutes(2);
    private static final Duration TRY_AGAIN = Duration.ofMinutes(15);
    /** An email about something older than this would only confuse, for example after mail was set up again. */
    private static final Duration TOO_OLD = Duration.ofHours(6);

    private final JdbcTemplate jdbc;
    private final StudentDirectory students;
    private final SiteMailer mailer;
    private final Translations translations;

    @Value("${app.public-site-url}")
    private String siteUrl;

    private record Line(UUID id, UUID studentId, NewsKind kind, String subject, String link) {
    }

    // ------------------------------------------------------------ what happened

    @ApplicationModuleListener
    void on(AssignmentReviewed event) {
        add(event.studentId(), event.approved() ? NewsKind.ANSWER_APPROVED : NewsKind.ANSWER_NEEDS_WORK, event.assignmentTitle(),
                "/assignments/class/" + event.lessonId() + "/" + event.assignmentId());
    }

    @ApplicationModuleListener
    void on(ProjectReviewed event) {
        add(event.studentId(), event.approved() ? NewsKind.PROJECT_APPROVED : NewsKind.PROJECT_NEEDS_WORK, event.projectTitle(), "/courses/" + event.courseId() + "/boss");
    }

    @ApplicationModuleListener
    void on(PaymentReviewed event) {
        NewsKind kind = switch (event.status()) {
            case APPROVED -> NewsKind.PAYMENT_APPROVED;
            case REJECTED -> NewsKind.PAYMENT_REJECTED;
            case REFUNDED -> NewsKind.PAYMENT_REFUNDED;
            case PENDING -> null;
        };
        if (kind == null) return;
        if (event.serviceRequestId() != null) tellClient(event, kind);
        else if (event.studentId() != null) {
            add(event.studentId(), kind, event.title(), event.pathId() != null ? "/paths/" + event.pathId() + "/checkout"
                    : event.courseId() == null ? "/learn#payments" : "/courses/" + event.courseId() + "/checkout");
        }
    }

    private void add(UUID studentId, NewsKind kind, String subject, String link) {
        // The account may have been deleted in the meantime.
        jdbc.update("INSERT INTO student_news (id, student_id, kind, subject, link, mail_after) SELECT ?, id, ?, ?, ?, ? FROM students WHERE id = ?",
                UUID.randomUUID(), kind.name(), subject, link, Timestamp.from(Instant.now().plus(GATHER)), studentId);
    }

    /** A client pays through the private link of their project and may have no account, so there is only the email. */
    private void tellClient(PaymentReviewed event, NewsKind kind) {
        if (!mailer.configured() || event.email() == null || event.email().isBlank()) return;
        String english = event.status() == PaymentStatus.APPROVED ? "Your payment for \"%s\" arrived. Thank you!" : kind.english;
        String arabic = event.status() == PaymentStatus.APPROVED ? "الدفعة بتاعة \"%s\" وصلت. شكرًا لك!" : kind.arabic;
        String link = address() + "/services/pay/" + event.serviceRequestId();
        try {
            mailer.send(event.email(), oneLine(english.formatted(event.title())), english.formatted(event.title()) + "\n" + link + "\n\n" + arabic.formatted(event.title()) + "\n" + link + "\n\nRyan Abdaul\n");
        } catch (MailException failure) {
            log.error("Could not tell a client about their payment", failure);
        }
    }

    // ------------------------------------------------------------ on the site

    NewsResponse latest(UUID studentId) {
        List<NewsItem> items = jdbc.query("SELECT id, kind, subject, link, read_at, created_at FROM student_news WHERE student_id = ? ORDER BY created_at DESC LIMIT " + SHOWN,
                (row, n) -> new NewsItem(row.getObject(1, UUID.class), NewsKind.valueOf(row.getString(2)), row.getString(3), row.getString(4),
                        row.getTimestamp(5) != null, row.getTimestamp(6).toInstant()), studentId);
        Long unread = jdbc.queryForObject("SELECT count(*) FROM student_news WHERE student_id = ? AND read_at IS NULL", Long.class, studentId);
        return new NewsResponse(unread == null ? 0 : unread, items);
    }

    void markRead(UUID studentId) {
        jdbc.update("UPDATE student_news SET read_at = now() WHERE student_id = ? AND read_at IS NULL", studentId);
    }

    // ------------------------------------------------------------ by email

    /** One email for everything a student hasn't seen on the site yet. */
    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    void sendEmails() {
        if (!mailer.configured()) return;
        Map<UUID, List<Line>> waiting = jdbc.query("""
                        SELECT n.id, n.student_id, n.kind, n.subject, n.link FROM student_news n
                        WHERE n.read_at IS NULL AND n.mailed_at IS NULL AND n.created_at > ?
                          AND NOT EXISTS (SELECT 1 FROM student_news later WHERE later.student_id = n.student_id
                                          AND later.read_at IS NULL AND later.mailed_at IS NULL AND later.mail_after > ?)
                        ORDER BY n.created_at""",
                (row, n) -> new Line(row.getObject(1, UUID.class), row.getObject(2, UUID.class), NewsKind.valueOf(row.getString(3)), row.getString(4), row.getString(5)),
                Timestamp.from(Instant.now().minus(TOO_OLD)), Timestamp.from(Instant.now())).stream()
                .collect(Collectors.groupingBy(Line::studentId, LinkedHashMap::new, Collectors.toList()));
        waiting.forEach((studentId, lines) -> students.findById(studentId).ifPresent(student -> send(student, lines)));
    }

    private void send(StudentRef student, List<Line> lines) {
        String first = say(lines.getFirst(), line -> line.kind().english, "en");
        String subject = oneLine(lines.size() == 1 ? first : first + " (+" + (lines.size() - 1) + ")");
        boolean sent = false;
        try {
            mailer.send(student.email(), subject, letter(lines));
            sent = true;
        } catch (MailException failure) {
            log.error("Could not send a student their news", failure);
        }
        String change = sent ? "mailed_at = ?" : "mail_after = ?";
        Timestamp when = Timestamp.from(sent ? Instant.now() : Instant.now().plus(TRY_AGAIN));
        for (Line line : lines) jdbc.update("UPDATE student_news SET " + change + " WHERE id = ?", when, line.id());
    }

    /** In both languages, because the site doesn't know which one a student reads. */
    private String letter(List<Line> lines) {
        return section(lines, line -> line.kind().english, "en") + "\n" + section(lines, line -> line.kind().arabic, "ar") + "\nRyan Abdaul\n";
    }

    private String section(List<Line> lines, Function<Line, String> words, String language) {
        return lines.stream().map(line -> say(line, words, language) + "\n" + address() + line.link() + "\n").collect(Collectors.joining("\n"));
    }

    private String say(Line line, Function<Line, String> words, String language) {
        return words.apply(line).formatted(withoutLevel(translations.of(language).getOrDefault(line.subject(), line.subject())));
    }

    private String address() {
        return siteUrl.replaceAll("/+$", "");
    }

    /** "[Hard] Design a Todo API". The table keeps the whole title, because its translation is found by it. */
    private static String withoutLevel(String title) {
        return title.replaceFirst("^\\s*\\[[^]]*]\\s*", "");
    }

    private static String oneLine(String subject) {
        return subject.replaceAll("\\s+", " ");
    }
}
