package com.ryan.personal_website_backend.shared;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Deleted items of one kind that can still be brought back. Every module offers its own. */
public interface TrashBin {

    /** Used in URLs, e.g. {@code article}. */
    String kind();

    List<TrashedItem> items();

    /** Throws {@code NotFoundException} when the item isn't in the trash. */
    void restore(UUID id);

    /** Deletes for good whatever was thrown away before {@code cutoff}. */
    void purge(Instant cutoff);
}
