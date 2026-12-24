package com.ryan.personal_website_backend.freelance.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The client asked (REQUESTED) or the admin offered (OFFERED); a yes from the other side starts the work. */
enum ChangeStatus { REQUESTED, OFFERED, BUILDING, DELIVERED, DECLINED }

@Entity
@Table(name = "service_changes")
@Getter
@Setter
@NoArgsConstructor
class ServiceChange {

    @Id
    private UUID id = UUID.randomUUID();
    @Column(name = "request_id", nullable = false)
    private UUID requestId;
    @Column(name = "from_client", nullable = false)
    private boolean fromClient;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ChangeStatus status;
    @Column(length = 200)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String note;
    /** The server to move to; null to stay. */
    @Column(length = 32)
    private String plan;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    /** At the prices of the day it was asked for or offered. */
    @ElementCollection
    @CollectionTable(name = "service_change_lines", joinColumns = @JoinColumn(name = "change_id"))
    @OrderColumn(name = "position")
    private List<PriceLine> lines = new ArrayList<>();
}

interface ServiceChangeRepo extends JpaRepository<ServiceChange, UUID> {

    List<ServiceChange> findByRequestIdOrderByCreatedAtDesc(UUID requestId);

    long countByRequestIdAndStatus(UUID requestId, ChangeStatus status);

    /** Held while deciding, so a double click can't add the price twice. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ServiceChange c WHERE c.id = :id AND c.requestId = :requestId")
    Optional<ServiceChange> lock(@Param("id") UUID id, @Param("requestId") UUID requestId);

    @Query("SELECT DISTINCT c.requestId FROM ServiceChange c WHERE c.status = :status")
    Set<UUID> findRequestsWith(@Param("status") ChangeStatus status);
}
