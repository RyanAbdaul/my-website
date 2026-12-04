package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** A code that unlocks a course for free (gifts, giveaways, partners). */
@Entity
@Table(name = "access_codes")
@Getter
@Setter
@NoArgsConstructor
class AccessCode {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    /** Null means unlimited. */
    @Column(name = "max_redemptions")
    private Integer maxRedemptions;

    @Column(nullable = false)
    private int redemptions;

    @Column(name = "expires_at")
    private Instant expiresAt;

    private String note;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    boolean isUsable(Instant now) {
        return active
                && (expiresAt == null || now.isBefore(expiresAt))
                && (maxRedemptions == null || redemptions < maxRedemptions);
    }
}
