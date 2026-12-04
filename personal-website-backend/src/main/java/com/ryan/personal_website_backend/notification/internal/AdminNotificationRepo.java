package com.ryan.personal_website_backend.notification.internal;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

interface AdminNotificationRepo extends JpaRepository<AdminNotification, UUID> {

    List<AdminNotification> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByReadAtIsNull();

    @Modifying
    @Query("UPDATE AdminNotification n SET n.readAt = :now WHERE n.readAt IS NULL")
    int markAllRead(@Param("now") Instant now);
}
