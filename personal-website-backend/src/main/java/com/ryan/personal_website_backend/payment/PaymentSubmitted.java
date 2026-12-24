package com.ryan.personal_website_backend.payment;

import java.math.BigDecimal;
import java.util.UUID;

/** A student, or a client of a service, submitted a payment receipt that needs review. Published after commit. */
public record PaymentSubmitted(UUID paymentId, String studentName, String courseTitle, BigDecimal amount,
                               String currency, PaymentMethod method) {
}
