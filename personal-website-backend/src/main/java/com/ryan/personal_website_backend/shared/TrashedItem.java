package com.ryan.personal_website_backend.shared;

import java.time.Instant;
import java.util.UUID;

public record TrashedItem(String kind, UUID id, String title, Instant deletedAt) {
}
