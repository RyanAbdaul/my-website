package com.ryan.personal_website_backend.payment.internal;

import com.ryan.personal_website_backend.payment.PaymentMethod;
import com.ryan.personal_website_backend.payment.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One payment attempt. Student and course details are copied in so the record and the refund
 * details survive even if the account or course is deleted later.
 */
@Entity
@Table(name = "payment_requests")
@Getter
@Setter
@NoArgsConstructor
class PaymentRequest {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(name = "student_id")
    private UUID studentId;

    @Column(name = "student_name", nullable = false)
    private String studentName;

    @Column(name = "student_email", nullable = false)
    private String studentEmail;

    @Column(name = "course_id")
    private UUID courseId;

    /** Set instead of the course when the student buys a path or a package. */
    @Column(name = "path_id")
    private UUID pathId;

    /** Set instead of the student and course when a client pays for a service. */
    @Column(name = "service_request_id")
    private UUID serviceRequestId;

    @Column(name = "course_title", nullable = false)
    private String courseTitle;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentMethod method;

    /** Where the money came from: the Vodafone Cash wallet number, or the InstaPay phone / email / IPA. */
    @Column(name = "sender_account", nullable = false)
    private String senderAccount;

    /** A phone number the admin can reach the student on. */
    @Column(name = "contact_phone", nullable = false, length = 32)
    private String contactPhone;

    @Column(name = "student_note", columnDefinition = "TEXT")
    private String studentNote;

    @Column(name = "receipt_key", nullable = false)
    private String receiptKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "admin_note", columnDefinition = "TEXT")
    private String adminNote;

    @Column(name = "refund_reference")
    private String refundReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "refunded_at")
    private Instant refundedAt;
}
