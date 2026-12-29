package com.ryan.personal_website_backend.activity;

/**
 * One task Claude did or tried, for the log.
 *
 * @param actor   the key it used, e.g. {@code Claude (Phone)}
 * @param action  what the task is called, e.g. "Add a course"
 * @param item    what it was about; null when it is about nothing in particular
 * @param changed whether it changes things, or only reads
 * @param worked  false when it was refused or failed
 */
public record ClaudeDid(String actor, String action, String item, boolean changed, boolean worked) {
}
