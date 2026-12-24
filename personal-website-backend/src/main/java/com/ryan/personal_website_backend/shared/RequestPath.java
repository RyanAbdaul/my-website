package com.ryan.personal_website_backend.shared;

import jakarta.servlet.http.HttpServletRequest;

/** The address of a request below {@code /api}, already cleaned up by the server ("/courses/..//admin" can't sneak through). */
public final class RequestPath {

    private RequestPath() {
    }

    public static String of(HttpServletRequest request) {
        return request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());
    }
}
