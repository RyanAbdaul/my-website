package com.ryan.personal_website_backend.payment.internal;

import com.ryan.personal_website_backend.payment.PaymentMethod;
import com.ryan.personal_website_backend.payment.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** How to pay with one method, shown on the checkout page. */
record PaymentMethodInfo(PaymentMethod method, String label, String receiver, String receiverPhone,
                         String accountName, String senderAccountLabel, String senderAccountHint,
                         String instructions) {
}

record PaymentOptionsResponse(String currency, String reviewTime, java.util.List<PaymentMethodInfo> methods) {
}

/** What a student sees about their own payments. */
record MyPaymentResponse(UUID id, UUID courseId, String courseTitle, BigDecimal amount, String currency,
                         PaymentMethod method, PaymentStatus status, String adminNote, Instant createdAt,
                         Instant reviewedAt) {
}

/** Everything the admin needs to verify a payment and, if needed, send the money back. */
record AdminPaymentResponse(UUID id, UUID studentId, String studentName, String studentEmail, UUID courseId,
                            String courseTitle, BigDecimal amount, String currency, PaymentMethod method,
                            String senderAccount, String contactPhone, String studentNote, String receiptUrl,
                            PaymentStatus status, String adminNote, String refundReference, Instant createdAt,
                            Instant reviewedAt, Instant refundedAt) {
}

record ApproveRequest(@Size(max = 2000) String note) {
}

record RejectRequest(@NotBlank(message = "please tell the student why") @Size(max = 2000) String reason) {
}

record RefundRequest(@Size(max = 255) String reference, @Size(max = 2000) String note) {
}
