package com.ryan.personal_website_backend.freelance.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "service_messages")
@Getter
@Setter
@NoArgsConstructor
class ServiceMessage {

    @Id
    private UUID id = UUID.randomUUID();
    @Column(name = "request_id", nullable = false)
    private UUID requestId;
    @Column(name = "from_client", nullable = false)
    private boolean fromClient;
    /** The client pressed "Report a problem". */
    @Column(nullable = false)
    private boolean problem;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;
    @Column(nullable = false)
    private boolean answered;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @ElementCollection
    @CollectionTable(name = "service_message_files", joinColumns = @JoinColumn(name = "message_id"))
    @OrderColumn(name = "position")
    private List<RequestFile> files = new ArrayList<>();
}

interface ServiceMessageRepo extends JpaRepository<ServiceMessage, UUID> {

    List<ServiceMessage> findByRequestIdOrderByCreatedAtAsc(UUID requestId);

    Optional<ServiceMessage> findFirstByRequestIdOrderByCreatedAtDesc(UUID requestId);

    Optional<ServiceMessage> findByIdAndRequestId(UUID id, UUID requestId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ServiceMessage m SET m.answered = true WHERE m.requestId = :requestId AND m.fromClient = true AND m.answered = false")
    void markAnswered(@Param("requestId") UUID requestId);

    @Query("SELECT DISTINCT m.requestId FROM ServiceMessage m WHERE m.fromClient = true AND m.answered = false")
    Set<UUID> findRequestsWaitingForAnAnswer();
}
