package com.ryan.personal_website_backend.payment.internal;

import com.ryan.personal_website_backend.shared.Localized;
import com.ryan.personal_website_backend.payment.PaymentMethod;
import com.ryan.personal_website_backend.payment.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** How to pay with one method, shown on the checkout page. The receiver fields and QR code may each be missing. */
record PaymentMethodInfo(PaymentMethod method, String label, String receiver, String receiverPhone, String qrUrl,
                         String accountName, String senderAccountLabel, String senderAccountHint,
                         String instructions) {
}

record PaymentOptionsResponse(String currency, String reviewTime, java.util.List<PaymentMethodInfo> methods) {
}

/** Where the money goes. A method shows at checkout when it is on and has somewhere to send the money. */
record MoneySettings(@NotNull @Valid InstapaySettings instapay, @NotNull @Valid VodafoneSettings vodafoneCash) {
}

record InstapaySettings(
        boolean on,
        @Size(max = 255) @Pattern(regexp = "^\\s*$|^\\s*[^\\s@]+@[^\\s@]+\\s*$", message = "should look like yourname@instapay") String address,
        @Size(max = 30) String phone,
        @Size(max = 1000) @Pattern(regexp = "^$|^/api/uploads/payments/[\\w-]+\\.\\w+$", message = "must be an uploaded picture") String qrUrl,
        @Size(max = 120) String name) {

    boolean offered() {
        return on && (address != null || phone != null || qrUrl != null);
    }
}

record VodafoneSettings(boolean on, @Size(max = 30) String number, @Size(max = 120) String name) {

    boolean offered() {
        return on && number != null;
    }
}

/** What a student sees about their own payments. {@code courseTitle}: of the course, the path or the package. */
record MyPaymentResponse(UUID id, UUID courseId, UUID pathId, @Localized String courseTitle, BigDecimal amount, String currency,
                         PaymentMethod method, PaymentStatus status, String adminNote, Instant createdAt,
                         Instant reviewedAt) {
}

/** A client's payment page. {@code amount} is null when there is nothing to pay; the newest payment comes first. */
record ServicePaymentResponse(String service, String packageEn, String packageAr, String plan, BigDecimal amount, String currency, java.util.List<MyPaymentResponse> payments) {
}

/** Everything the admin needs to verify a payment and, if needed, send the money back. */
record AdminPaymentResponse(UUID id, UUID studentId, String studentName, String studentEmail, UUID courseId, UUID pathId, UUID serviceRequestId,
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
