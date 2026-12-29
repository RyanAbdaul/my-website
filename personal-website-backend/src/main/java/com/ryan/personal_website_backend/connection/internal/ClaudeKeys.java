package com.ryan.personal_website_backend.connection.internal;

import com.ryan.personal_website_backend.activity.SuspiciousActivity;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.RateLimit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** {@code canChange}: false for a key that only reads. */
record ClaudeKey(UUID id, String name, boolean canChange, Instant createdAt, Instant endsAt, Instant lastUsedAt, Instant revokedAt) {
}

/** Makes, checks and revokes the keys. */
@Service
@RequiredArgsConstructor
class ClaudeKeys {

    static final Duration LASTS = Duration.ofDays(90);
    private static final String LINK = "/admin/claude";
    /** Makes a key easy to recognise, for people and for tools that look for leaked secrets. */
    private static final String PREFIX = "ryan_claude_";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final RowMapper<ClaudeKey> ROW = (row, n) -> new ClaudeKey(row.getObject("id", UUID.class), row.getString("name"), row.getBoolean("can_change"),
            instant(row.getTimestamp("created_at")), instant(row.getTimestamp("ends_at")), instant(row.getTimestamp("last_used_at")), instant(row.getTimestamp("revoked_at")));

    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    record NewKey(String key, ClaudeKey saved) {
    }

    List<ClaudeKey> all() {
        return jdbc.query("SELECT * FROM claude_keys ORDER BY created_at DESC", ROW);
    }

    /** The only time the key itself can be seen. */
    @Transactional
    NewKey make(String name, boolean canChange) {
        byte[] secret = new byte[32];
        RANDOM.nextBytes(secret);
        String key = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO claude_keys (id, name, key_hash, can_change, ends_at) VALUES (?, ?, ?, ?, ?)",
                id, name.trim(), hash(key), canChange, Timestamp.from(Instant.now().plus(LASTS)));
        ActivityNote.about(name.trim());
        events.publishEvent(new SuspiciousActivity("A key for Claude was made", "It is called \"" + name.trim() + "\". If it wasn't you, revoke it and change your password.", LINK));
        return new NewKey(key, jdbc.queryForObject("SELECT * FROM claude_keys WHERE id = ?", ROW, id));
    }

    @Transactional
    void revoke(UUID id) {
        ClaudeKey key = jdbc.query("SELECT * FROM claude_keys WHERE id = ?", ROW, id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("This key doesn't exist."));
        jdbc.update("UPDATE claude_keys SET revoked_at = now() WHERE id = ? AND revoked_at IS NULL", id);
        ActivityNote.about(key.name());
    }

    /** The key behind a request, if it still counts. */
    @RateLimit
    public Optional<ClaudeKey> use(String key) {
        if (!key.startsWith(PREFIX)) return Optional.empty();
        return jdbc.query("UPDATE claude_keys SET last_used_at = now() WHERE key_hash = ? AND revoked_at IS NULL AND ends_at > now() RETURNING *", ROW, hash(key)).stream().findFirst();
    }

    /** Runs once a day, so each key is mentioned once. */
    @Scheduled(cron = "0 0 10 * * *", zone = "Africa/Cairo")
    @Transactional
    public void tellBeforeOneEnds() {
        jdbc.query("SELECT * FROM claude_keys WHERE revoked_at IS NULL AND ends_at > now() + interval '6 days' AND ends_at <= now() + interval '7 days'", ROW)
                .forEach(key -> events.publishEvent(new SuspiciousActivity("Claude's key ends in a week",
                        "\"" + key.name() + "\" stops working then. Make a new one and add the connector in Claude again.", LINK)));
    }

    /** A key is 32 random bytes, so unlike a password it needs no slow hash. */
    private static String hash(String key) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static Instant instant(Timestamp time) {
        return time == null ? null : time.toInstant();
    }
}
