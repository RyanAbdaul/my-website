package com.ryan.personal_website_backend.notification.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Published with every new admin notification; it reaches the phones after the notification is saved. */
record AdminAlert(String title, String body, String link) {
}

record PushDevice(UUID id, String endpoint, String device, Instant createdAt) {
}

/** Sends one encrypted message to a push service. Separate so tests can stand in for Apple and Google. */
@Component
class PushClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    /** @return the HTTP status */
    int post(URI endpoint, String authorization, byte[] body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(15))
                .header("Authorization", authorization)
                .header("Content-Encoding", "aes128gcm")
                .header("Content-Type", "application/octet-stream")
                .header("TTL", String.valueOf(Duration.ofDays(1).toSeconds()))
                .header("Urgency", "high")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body)).build();
        return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}

/** Alerts on the admin's phones and computers, also while the site is closed. */
@Service
@RequiredArgsConstructor
class PushService {

    private static final Logger log = LoggerFactory.getLogger(PushService.class);

    private final JdbcTemplate jdbc;
    private final PushClient client;
    private final ObjectMapper json;

    @Value("${app.public-site-url}")
    private String siteUrl;

    private record Keys(String publicKey, ECPrivateKey privateKey) {
    }

    private record Subscription(UUID id, String endpoint, String p256dh, String auth) {
    }

    String publicKey() {
        return keys().publicKey();
    }

    List<PushDevice> devices() {
        return jdbc.query("SELECT id, endpoint, device, created_at FROM push_subscriptions ORDER BY created_at", (row, n) ->
                new PushDevice(row.getObject("id", UUID.class), row.getString("endpoint"), row.getString("device"),
                        row.getTimestamp("created_at").toInstant()));
    }

    /** Checks the phone's keys now, so a broken subscription can't fail silently later. */
    void subscribe(String endpoint, String p256dh, String auth, String device) {
        try {
            if (!"https".equals(URI.create(endpoint).getScheme())) throw new BadRequestException("Unsupported push service.");
            WebPush.publicKey(WebPush.decode(p256dh));
            if (WebPush.decode(auth).length != 16) throw new BadRequestException("This browser sent an invalid key.");
        } catch (GeneralSecurityException | IllegalArgumentException invalid) {
            throw new BadRequestException("This browser sent an invalid key.");
        }
        jdbc.update("""
                INSERT INTO push_subscriptions (id, endpoint, p256dh, auth, device, created_at) VALUES (?, ?, ?, ?, ?, now())
                ON CONFLICT (endpoint) DO UPDATE SET p256dh = excluded.p256dh, auth = excluded.auth, device = excluded.device""",
                UUID.randomUUID(), endpoint, p256dh, auth, device);
    }

    void forget(UUID id) {
        jdbc.update("DELETE FROM push_subscriptions WHERE id = ?", id);
    }

    @Async
    @TransactionalEventListener
    void on(AdminAlert alert) {
        send(alert);
    }

    /** @return how many devices accepted the alert */
    int send(AdminAlert alert) {
        List<Subscription> phones = jdbc.query("SELECT id, endpoint, p256dh, auth FROM push_subscriptions", (row, n) ->
                new Subscription(row.getObject("id", UUID.class), row.getString("endpoint"), row.getString("p256dh"), row.getString("auth")));
        if (phones.isEmpty()) return 0;
        Map<String, String> content = new LinkedHashMap<>();
        content.put("title", alert.title());
        content.put("body", alert.body());
        content.put("link", alert.link());
        byte[] message = json.writeValueAsBytes(content);
        Keys keys = keys();
        return (int) phones.stream().filter(phone -> deliver(phone, message, keys)).count();
    }

    /** One phone that fails must not keep the alert from the others. */
    private boolean deliver(Subscription phone, byte[] message, Keys keys) {
        try {
            URI endpoint = URI.create(phone.endpoint());
            String authorization = WebPush.authorization(endpoint.getScheme() + "://" + endpoint.getAuthority(), siteUrl,
                    Instant.now().plus(Duration.ofHours(12)), keys.privateKey(), keys.publicKey());
            int status = client.post(endpoint, authorization, WebPush.encrypt(message, phone.p256dh(), phone.auth()));
            if (status == 404 || status == 410) forget(phone.id()); // alerts were turned off on that phone
            else if (status >= 300) log.warn("A push service refused an alert with status {}", status);
            return status < 300;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException | GeneralSecurityException | IllegalArgumentException failure) {
            log.warn("Could not send an alert to a phone: {}", failure.toString());
            return false;
        }
    }

    /** Phones are tied to these keys, so they are made once and kept. */
    private Keys keys() {
        try {
            if (stored().isEmpty()) {
                KeyPair pair = WebPush.newKeyPair();
                jdbc.update("INSERT INTO push_keys (id, public_key, private_key) VALUES (1, ?, ?) ON CONFLICT DO NOTHING",
                        WebPush.encode(WebPush.encode((ECPublicKey) pair.getPublic())), WebPush.encode(WebPush.encode((ECPrivateKey) pair.getPrivate())));
            }
            String[] keys = stored().getFirst();
            return new Keys(keys[0], WebPush.privateKey(WebPush.decode(keys[1])));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private List<String[]> stored() {
        return jdbc.query("SELECT public_key, private_key FROM push_keys", (row, n) -> new String[]{row.getString(1), row.getString(2)});
    }
}
