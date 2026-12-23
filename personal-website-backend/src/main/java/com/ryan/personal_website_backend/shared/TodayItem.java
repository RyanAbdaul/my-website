package com.ryan.personal_website_backend.shared;

import java.time.Instant;

/**
 * Something waiting for the admin.
 *
 * @param kind  e.g. {@code PAYMENT}, {@code SUBMISSION}, {@code DRAFT_ARTICLE}
 * @param dueBy when it was promised to be done; null when nobody is waiting
 * @param link  where in the admin panel it is handled
 */
public record TodayItem(String kind, String title, String subtitle, Instant since, Instant dueBy, String link) {
}
