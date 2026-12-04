package com.ryan.personal_website_backend.identity;

import java.time.Instant;
import java.util.UUID;

/** Read-only view of a student account that other modules may hold on to. */
public record StudentRef(UUID id, String name, String email, Instant joinedAt, boolean admin) {
}
