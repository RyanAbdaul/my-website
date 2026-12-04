package com.ryan.personal_website_backend.course;

import java.math.BigDecimal;
import java.util.UUID;

public record CourseSummary(UUID id, String title, BigDecimal price, String thumbnailLink, boolean purchasable) {

    public boolean free() {
        return price.signum() == 0;
    }
}
