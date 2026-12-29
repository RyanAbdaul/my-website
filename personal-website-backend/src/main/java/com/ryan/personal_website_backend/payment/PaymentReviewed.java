package com.ryan.personal_website_backend.payment;

import java.util.UUID;

/**
 * The admin accepted a payment, refused it, or sent the money back. Published after commit.
 * Either the student and the course or path are there, or the service request of a client, who may have no account.
 */
public record PaymentReviewed(UUID studentId, UUID courseId, UUID pathId, UUID serviceRequestId, String email, String title, PaymentStatus status) {
}
