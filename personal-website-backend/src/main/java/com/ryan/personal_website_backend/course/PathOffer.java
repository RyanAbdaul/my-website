package com.ryan.personal_website_backend.course;

import java.math.BigDecimal;
import java.util.UUID;

/** A path or package that can be bought right now. */
public record PathOffer(UUID id, String title, BigDecimal price) {
}
