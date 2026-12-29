package com.ryan.personal_website_backend.payment.internal;

import com.ryan.personal_website_backend.payment.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface PaymentRequestRepo extends JpaRepository<PaymentRequest, UUID> {

    List<PaymentRequest> findByStudentIdOrderByCreatedAtDesc(UUID studentId);

    boolean existsByStudentIdAndCourseIdAndStatus(UUID studentId, UUID courseId, PaymentStatus status);

    boolean existsByStudentIdAndPathIdAndStatus(UUID studentId, UUID pathId, PaymentStatus status);

    List<PaymentRequest> findByServiceRequestIdOrderByCreatedAtDesc(UUID serviceRequestId);

    boolean existsByServiceRequestIdAndStatus(UUID serviceRequestId, PaymentStatus status);

    @Query("""
            SELECT p FROM PaymentRequest p
            WHERE p.status IN :statuses
              AND (:query = ''
                   OR LOWER(p.studentName) LIKE CONCAT('%', :query, '%')
                   OR LOWER(p.studentEmail) LIKE CONCAT('%', :query, '%')
                   OR LOWER(p.courseTitle) LIKE CONCAT('%', :query, '%')
                   OR LOWER(p.senderAccount) LIKE CONCAT('%', :query, '%')
                   OR p.contactPhone LIKE CONCAT('%', :query, '%'))
            """)
    Page<PaymentRequest> search(@Param("statuses") Collection<PaymentStatus> statuses,
                                @Param("query") String lowerCaseQuery, Pageable pageable);

    List<PaymentRequest> findByStatusInOrderByCreatedAtAsc(Collection<PaymentStatus> statuses, Pageable pageable);

    long countByStatus(PaymentStatus status);

    /** Held while deciding, so a double click can't approve or refund the same payment twice. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentRequest p WHERE p.id = :id")
    Optional<PaymentRequest> lock(@Param("id") UUID id);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM PaymentRequest p WHERE p.status = :status")
    BigDecimal sumByStatus(@Param("status") PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM PaymentRequest p WHERE p.status = :status AND p.reviewedAt >= :since")
    BigDecimal sumByStatusReviewedSince(@Param("status") PaymentStatus status, @Param("since") Instant since);
}
