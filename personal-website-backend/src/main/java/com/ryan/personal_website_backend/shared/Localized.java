package com.ryan.personal_website_backend.shared;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import tools.jackson.databind.annotation.JsonSerialize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Content that visitors get in their own language when it has been translated (see {@link Translations}).
 * Only for responses to visitors: the admin panel always works with the original.
 */
@JacksonAnnotationsInside
@JsonSerialize(using = LocalizedText.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Localized {

    /** For a list or an array of texts. */
    @JacksonAnnotationsInside
    @JsonSerialize(contentUsing = LocalizedText.class)
    @Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
    @Retention(RetentionPolicy.RUNTIME)
    @interface Each {
    }
}
