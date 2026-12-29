package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

/** "Forgot password": emails a link that works once and for a short time. */
@Service
@RequiredArgsConstructor
class PasswordResetService {

    static final Duration VALID_FOR = Duration.ofMinutes(30);
    /** A new student may not read their email the same day. */
    static final Duration WELCOME_VALID_FOR = Duration.ofDays(3);
    private static final Duration BETWEEN_EMAILS = Duration.ofMinutes(1);
    private static final int MAX_EMAILS_PER_HOUR = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepo userRepo;
    private final PasswordResetTokenRepo tokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PasswordResetMailer mailer;
    private final ApplicationEventPublisher events;

    /** Quietly does nothing for unknown addresses or too many requests, so it never reveals who has an account. */
    @Transactional
    public void request(PasswordResetRequest request) {
        if (!mailer.configured()) throw new BadRequestException("Password reset by email is not available. Please contact us.");
        ActivityNote.about(request.email().trim());
        Instant now = Instant.now();
        Instant anHourAgo = now.minus(Duration.ofHours(1));
        tokens.deleteOver(anHourAgo, now); // the newer ones count for the limit
        userRepo.findByEmailIgnoreCase(request.email().trim()).ifPresent(user -> {
            var recent = tokens.findByUserIdAndCreatedAtAfter(user.getId(), anHourAgo);
            boolean tooSoon = recent.stream().anyMatch(token -> token.getCreatedAt().isAfter(now.minus(BETWEEN_EMAILS)));
            if (tooSoon || recent.size() >= MAX_EMAILS_PER_HOUR) return;

            String token = newToken(user, now, VALID_FOR);
            events.publishEvent(new PasswordResetRequested(user.getEmail(), token, "ar".equals(request.language()), false));
        });
    }

    void requireEmail() {
        if (!mailer.configured()) throw new BadRequestException("The site can't send email yet, so a new student couldn't choose a password.");
    }

    /** For an account somebody else made: the same link, with friendlier words and more time. */
    @Transactional
    public void welcome(User user, boolean arabic) {
        String token = newToken(user, Instant.now(), WELCOME_VALID_FOR);
        events.publishEvent(new PasswordResetRequested(user.getEmail(), token, arabic, true));
    }

    private String newToken(User user, Instant now, Duration validFor) {
        byte[] secret = new byte[32];
        RANDOM.nextBytes(secret);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        tokens.save(new PasswordResetToken(user.getId(), hash(token), now, now.plus(validFor)));
        return token;
    }

    /** Sets the new password, signs the account out everywhere else, and signs the visitor in. */
    @Transactional
    public AuthenticationResponse confirm(ConfirmPasswordResetRequest request) {
        PasswordResetToken token = tokens.findByTokenHash(hash(request.token()))
                .filter(found -> found.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(PasswordResetService::invalidLink);
        if (tokens.deleteAllOf(token.getUserId()) == 0) throw invalidLink();
        User user = userRepo.findById(token.getUserId()).orElseThrow(PasswordResetService::invalidLink);
        ActivityNote.about(user.getEmail());
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setSessionsValidFrom(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        return new AuthenticationResponse(jwtService.generateToken(user), user.role());
    }

    private static BadRequestException invalidLink() {
        return new BadRequestException("This link has expired or was already used. Ask for a new one.");
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}

/** Published inside the transaction; the email goes out after it commits. */
record PasswordResetRequested(String email, String token, boolean arabic, boolean welcome) {
    @Override
    public String toString() {
        return "PasswordResetRequested[token hidden]";
    }
}
