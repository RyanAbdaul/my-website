package com.ryan.personal_website_backend.shared;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** Names the item a request is about, so the logs can say "Deleted a course: SQL Basics". */
public final class ActivityNote {

    public static final String ATTRIBUTE = ActivityNote.class.getName();
    /** The signed-in account behind a request, also when the request is refused later. */
    public static final String ACTOR = ATTRIBUTE + ".actor";
    /** A protection that didn't work during a request that went on anyway; the admin gets a warning. */
    public static final String BROKEN = ATTRIBUTE + ".broken";

    private ActivityNote() {
    }

    /** Does nothing outside a web request. */
    public static void about(String item) {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request != null) request.setAttribute(ATTRIBUTE, item, RequestAttributes.SCOPE_REQUEST);
    }
}
