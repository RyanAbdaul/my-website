package com.ryan.personal_website_backend.identity.internal;

public enum Role {
    STUDENT,
    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
