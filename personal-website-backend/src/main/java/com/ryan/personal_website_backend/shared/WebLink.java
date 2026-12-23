package com.ryan.personal_website_backend.shared;

/** Validation for links shown publicly: blank, or a full http(s) address (so never {@code javascript:}). */
public final class WebLink {

    public static final String PATTERN = "(?i)^\\s*$|^\\s*https?://\\S+\\s*$";
    public static final String MESSAGE = "must be a full link starting with https://";

    private WebLink() {
    }
}
