package com.ryan.personal_website_backend.shared;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** Names the item an admin request is about, so the activity log can say "Deleted a course: SQL Basics". */
public final class ActivityNote {

    public static final String ATTRIBUTE = ActivityNote.class.getName();

    private ActivityNote() {
    }

    /** Does nothing outside a web request. */
    public static void about(String item) {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request != null) request.setAttribute(ATTRIBUTE, item, RequestAttributes.SCOPE_REQUEST);
    }
}
