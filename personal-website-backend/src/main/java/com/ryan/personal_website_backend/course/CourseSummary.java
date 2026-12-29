package com.ryan.personal_website_backend.course;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code listed}: visitors find it on the site. {@code purchasable}: somebody new can join it too. {@code price}: what it
 * costs alone; when that is 0 and it isn't {@code free}, it is sold only with a path.
 */
public record CourseSummary(UUID id, String title, BigDecimal price, String thumbnailLink, boolean listed, boolean purchasable,
                            boolean free) {

    public boolean soldAlone() {
        return price.signum() > 0;
    }
}
