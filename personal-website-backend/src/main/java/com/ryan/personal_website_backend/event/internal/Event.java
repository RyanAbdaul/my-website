package com.ryan.personal_website_backend.event.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "events")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
class Event {

    @Id
    private UUID id = UUID.randomUUID();
    @Column(nullable = false, length = 200)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;
    @Column(name = "join_url", length = 500)
    private String joinUrl;
    @Column(name = "recording_url", length = 500)
    private String recordingUrl;
    /** Null means everyone is welcome. */
    private Integer capacity;
    @Column(nullable = false)
    private boolean draft;
    @Column(nullable = false)
    private boolean cancelled;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "deleted_at")
    private Instant deletedAt;

    Instant endsAt() {
        return startsAt.plus(Duration.ofMinutes(durationMinutes));
    }
}

interface EventRepo extends JpaRepository<Event, UUID> {

    List<Event> findAllByOrderByStartsAtDesc();

    List<Event> findByDraftTrueOrderByCreatedAtAsc(Pageable pageable);

    /** Held while signing up, so two students can't both take the last seat. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> lock(@Param("id") UUID id);
}
