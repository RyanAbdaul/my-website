package com.ryan.personal_website_backend.payment;

public enum PaymentStatus {
    /** Waiting for the admin to check the receipt. */
    PENDING,
    /** Money received; the student has access. */
    APPROVED,
    /** Not accepted; the money (if any) still has to be returned. */
    REJECTED,
    /** The money was sent back to the student. */
    REFUNDED
}
