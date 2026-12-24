package com.ryan.personal_website_backend.freelance.internal;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A price, in dollars or pounds, that fits the price list. */
@NotNull
@DecimalMin("0")
@DecimalMax("100000")
@Digits(integer = 6, fraction = 2)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@interface Price {
    String message() default "must be a price between 0 and 100000";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
