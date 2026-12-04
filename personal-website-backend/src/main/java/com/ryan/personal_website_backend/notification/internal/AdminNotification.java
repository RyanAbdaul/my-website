package com.ryan.personal_website_backend.notification.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admin_notifications")
@Getter
@Setter
@NoArgsConstructor
class AdminNotification {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false, length = 64)
    private String type;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String body;

    /** Where in the admin panel this points, e.g. {@code /admin/payments/<id>}. */
    private String link;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    AdminNotification(String type, String title, String body, String link) {
        this.type = type;
        this.title = title;
        this.body = body;
        this.link = link;
    }
}
