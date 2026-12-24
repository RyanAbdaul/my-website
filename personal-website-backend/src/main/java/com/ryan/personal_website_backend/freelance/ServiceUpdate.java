package com.ryan.personal_website_backend.freelance;

import java.util.UUID;

/** A client did something on their project page: wrote, reported a problem, or agreed to the terms. */
public record ServiceUpdate(UUID requestId, String title, String text) {
}
