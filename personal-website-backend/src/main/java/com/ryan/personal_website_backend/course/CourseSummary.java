package com.ryan.personal_website_backend.course;

import java.math.BigDecimal;
import java.util.UUID;

/** {@code listed}: visitors find it on the site. {@code purchasable}: somebody new can join it too. */
public record CourseSummary(UUID id, String title, BigDecimal price, String thumbnailLink, boolean listed, boolean purchasable) {

    public boolean free() {
        return price.signum() == 0;
    }
}
