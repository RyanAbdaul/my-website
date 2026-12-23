package com.ryan.personal_website_backend.shared;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Items of one kind that can be pinned to the top of the site. */
public interface PinSource {

    record Target(String title, String link) {
    }

    /** e.g. {@code COURSE}. */
    String pinKind();

    /** The items visitors may see right now; drafts and deleted ones are left out. */
    Map<UUID, Target> findPublic(Collection<UUID> ids);
}
