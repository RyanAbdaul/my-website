package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.activity.SuspiciousActivity;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

enum LogKind {SIGN_IN, MONEY, LEARNING, CLIENTS, BROWSING, PROBLEM, OTHER}

/** One line of the log; see the table {@code site_log}. */
record LogEntry(Instant at, LogKind kind, String action, String item, String actor, String visitor, String address, String device, String path, Integer status) {

    boolean worked() {
        return status == null || status < 400;
    }

    /** Whoever it was, as well as we know. */
    String who() {
        return actor != null ? actor : address != null ? "a visitor at " + address : "a visitor";
    }
}

/** Writes the log of what visitors do, and warns the admin when a pattern looks wrong. */
@Component
@RequiredArgsConstructor
class SiteLog {

    static final String SIGNED_IN = "Signed in";
    static final String WRONG_PASSWORD = "Wrong password";
    static final String NEW_PASSWORD = "Set a new password";
    static final String CHANGED_PASSWORD = "Changed the password";
    static final String USED_CODE = "Used an access code";
    static final String PAID = "Sent a payment";
    static final String SERVER_FAILED = "The server failed";
    static final String NOT_ADMIN = "Tried to use the admin panel";
    static final String TOO_MANY = "Was stopped for too many tries";
    static final String NOT_CLAUDE = "Tried to use Claude's connection";
    static final String NO_ROBOT_CHECK = "Got in without the robot check";

    private static final Logger log = LoggerFactory.getLogger(SiteLog.class);
    private static final String PROBLEMS = "/admin/activity?kind=PROBLEM";
    private static final String SIGN_INS = "/admin/activity?kind=SIGN_IN";
    /** The same warning isn't repeated within this time. */
    private static final Duration QUIET = Duration.ofHours(1);
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);
    /**
     * More than this in a minute from everyone together isn't written, so a flood can't fill the disk. What browsers
     * report, which anyone can make up, has a limit of its own: a flood of it must not hide the lines that raise alerts.
     */
    private static final int MOST_PER_MINUTE = 3000, MOST_REPORTED_PER_MINUTE = 2000;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;
    private final Map<String, Instant> warned = new ConcurrentHashMap<>();
    private final AtomicInteger thisMinute = new AtomicInteger();
    private final AtomicInteger reportedThisMinute = new AtomicInteger();

    /** Never fails: what is being logged has already happened. */
    void write(LogEntry e) {
        boolean reported = e.status() == null; // by a browser; everything else has the server's answer
        if (reported ? reportedThisMinute.incrementAndGet() > MOST_REPORTED_PER_MINUTE : thisMinute.incrementAndGet() > MOST_PER_MINUTE) return;
        try {
            jdbc.update("INSERT INTO site_log (id, happened_at, kind, action, item, actor, visitor, address, device, path, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    UUID.randomUUID(), Timestamp.from(e.at()), e.kind().name(), cut(e.action(), 255), cut(e.item(), 255), cut(e.actor(), 255), cut(e.visitor(), 36), cut(e.address(), 45),
                    cut(e.device(), 60), cut(e.path(), 255), e.status());
            if (e.kind() != LogKind.BROWSING) watch(e);
        } catch (RuntimeException unavailable) {
            log.error("Could not log: {}", e.action(), unavailable);
        }
    }

    /** Warns in the admin panel and on the admin's phone, once per {@code key} and hour. */
    void warn(String key, String title, String text, String link) {
        Instant now = Instant.now();
        Instant last = warned.get(key);
        if (last != null && last.isAfter(now.minus(QUIET))) return;
        warned.put(key, now);
        // The notification module listens once this commits.
        transaction.executeWithoutResult(status -> events.publishEvent(new SuspiciousActivity(title, text, link)));
    }

    // ------------------------------------------------------------ what looks wrong

    private void watch(LogEntry e) {
        String from = " From " + (e.address() == null ? "an unknown address" : e.address()) + (e.device() == null ? "." : ", " + e.device() + ".");
        switch (e.action()) {
            case WRONG_PASSWORD -> {
                boolean mine = isAdmin(e.item());
                long tries = count("action = ? AND lower(item) = lower(?)", TEN_MINUTES, WRONG_PASSWORD, e.item());
                if (tries >= (mine ? 3 : 6)) {
                    warn("password:" + String.valueOf(e.item()).toLowerCase(), mine ? "Someone may be trying to get into your account" : "Someone keeps guessing a password",
                            tries + " wrong passwords for " + e.item() + " in 10 minutes." + from, SIGN_INS);
                }
                long all = count("action = ?", TEN_MINUTES, WRONG_PASSWORD);
                if (all >= 25) warn("passwords", "Many wrong passwords", all + " in 10 minutes, for different accounts.", SIGN_INS);
            }
            case SIGNED_IN -> {
                // This sign-in is one of them.
                if (isAdmin(e.actor()) && count("action = ? AND lower(actor) = lower(?) AND address IS NOT DISTINCT FROM ? AND device IS NOT DISTINCT FROM ?",
                        Duration.ofDays(30), SIGNED_IN, e.actor(), e.address(), e.device()) <= 1) {
                    warn("admin:" + e.address() + e.device(), "Your admin account was opened from a new place", "If it wasn't you, close the site and change your password." + from, SIGN_INS);
                }
            }
            case CHANGED_PASSWORD, NEW_PASSWORD -> {
                if (e.worked() && isAdmin(e.actor())) warn("admin-password", "Your admin password was changed", "If it wasn't you, close the site and write to your hosting company." + from, SIGN_INS);
            }
            case USED_CODE -> {
                if (e.worked()) return;
                long tries = count("action = ? AND status >= 400 AND actor = ?", TEN_MINUTES, USED_CODE, e.actor());
                if (tries >= 5) warn("codes:" + e.actor(), "Someone keeps guessing access codes", e.who() + " tried " + tries + " wrong codes in 10 minutes.", "/admin/activity?kind=LEARNING");
            }
            case PAID -> {
                long sent = count("action = ? AND COALESCE(actor, address) = ?", Duration.ofHours(1), PAID, e.actor() != null ? e.actor() : e.address());
                if (sent >= 4) warn("payments:" + e.who(), "Many payments from one person", e.who() + " sent " + sent + " payments in an hour. Check the screenshots carefully.", "/admin/activity?kind=MONEY");
            }
            case SERVER_FAILED -> {
                long failures = count("action = ?", TEN_MINUTES, SERVER_FAILED);
                if (failures >= 5) warn("failures", "The site keeps failing", failures + " errors in 10 minutes. The last one: " + e.item() + ".", PROBLEMS);
            }
            case NOT_ADMIN -> {
                long tries = count("action = ? AND actor = ?", TEN_MINUTES, NOT_ADMIN, e.actor());
                if (tries >= 3) warn("not-admin:" + e.actor(), "Someone is trying to use the admin panel", e.who() + ", " + tries + " times in 10 minutes. They were refused every time.", PROBLEMS);
            }
            case NOT_CLAUDE -> {
                long tries = count("action = ?", TEN_MINUTES, NOT_CLAUDE);
                if (tries >= 5) warn("not-claude", "Claude's connection keeps refusing someone", tries + " times in 10 minutes. If you use an old key in Claude, make a new one. Otherwise nothing is needed: they didn't get in." + from, "/admin/claude");
            }
            case NO_ROBOT_CHECK -> warn("robot", "The robot check isn't working", "People can still sign in, but robots aren't stopped. " + e.item(), PROBLEMS);
            case TOO_MANY -> {
                long stopped = count("action = ?", TEN_MINUTES, TOO_MANY);
                if (stopped >= 20) warn("too-many", "Someone is sending too many requests", stopped + " were refused in 10 minutes." + from, PROBLEMS);
            }
            default -> {
            }
        }
    }

    private long count(String where, Duration within, Object... values) {
        Object[] all = new Object[values.length + 1];
        System.arraycopy(values, 0, all, 0, values.length);
        all[values.length] = Timestamp.from(Instant.now().minus(within));
        Long found = jdbc.queryForObject("SELECT COUNT(*) FROM site_log WHERE " + where + " AND happened_at > ?", Long.class, all);
        return found == null ? 0 : found;
    }

    private boolean isAdmin(String email) {
        return email != null && Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM users u JOIN user_authorities a ON a.user_id = u.id WHERE lower(u.email) = lower(?) AND a.authority = 'ROLE_ADMIN')""",
                Boolean.class, email.trim()));
    }

    // ------------------------------------------------------------ housekeeping

    @Scheduled(fixedRate = 60_000)
    void nextMinute() {
        int lines = thisMinute.getAndSet(0);
        int reported = reportedThisMinute.getAndSet(0);
        if (lines > MOST_PER_MINUTE) log.warn("{} log lines in a minute, only {} were written", lines, MOST_PER_MINUTE);
        if (reported > MOST_REPORTED_PER_MINUTE) log.warn("{} lines from browsers in a minute, only {} were written", reported, MOST_REPORTED_PER_MINUTE);
    }

    /** Clicks and page views stay for two weeks, everything else for 90 days. */
    @Scheduled(cron = "0 45 4 * * *")
    void forgetOldLines() {
        jdbc.update("DELETE FROM site_log WHERE happened_at < now() - CASE WHEN kind = 'BROWSING' THEN interval '14 days' ELSE interval '90 days' END");
        warned.values().removeIf(last -> last.isBefore(Instant.now().minus(QUIET)));
    }

    private static String cut(String text, int longest) {
        return text == null || text.length() <= longest ? text : text.substring(0, longest - 1) + "…";
    }
}
