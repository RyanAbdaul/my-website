package com.ryan.personal_website_backend.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentView(UUID id, UUID courseId, UUID pathId, String courseTitle, BigDecimal amount, String currency,
                          PaymentMethod method, PaymentStatus status, Instant createdAt, Instant reviewedAt) {
}
