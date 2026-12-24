package com.ryan.personal_website_backend.freelance;

import java.util.UUID;

/** A client asked for a service. {@code what} is a short description, e.g. "a website". */
public record ServiceRequested(UUID requestId, String clientName, String what) {
}
