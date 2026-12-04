package com.ryan.personal_website_backend.course;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Read-only course information for other modules. */
public interface CourseCatalog {

    Optional<CourseSummary> find(UUID courseId);

    /** Throws {@code NotFoundException} when the course does not exist. */
    CourseSummary require(UUID courseId);

    Map<UUID, CourseSummary> findAll(Collection<UUID> courseIds);

    List<CourseSummary> all();
}
