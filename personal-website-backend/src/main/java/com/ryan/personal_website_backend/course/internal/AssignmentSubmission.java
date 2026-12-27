package com.ryan.personal_website_backend.course.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Only changed columns are saved: a review and the background check may write to the same answer at the same time. */
@DynamicUpdate
@Entity
@Table(name = "assignment_submissions")
@Getter
@Setter
@NoArgsConstructor
class AssignmentSubmission {

    enum Status {
        /** Waiting for the admin's review. */
        PENDING,
        /** Accepted. */
        APPROVED,
        /** Not accepted yet; the student can fix it and submit again. */
        NEEDS_WORK
    }

    /** What running the code showed. For the admin only: it never reaches the student, and it decides nothing by itself. */
    enum Check {
        WAITING,
        PASSED,
        /** Right, apart from something like spaces or capital letters. */
        PASSED_LOOSELY,
        FAILED,
        /** Nothing to run, or it couldn't be run. */
        UNCHECKED
    }

    @Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String code;

    @Column(name = "student_note", columnDefinition = "TEXT")
    private String studentNote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status = Status.PENDING;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    @Column(name = "corrected_solution", columnDefinition = "TEXT")
    private String correctedSolution;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "check_result", nullable = false, length = 20)
    private Check checkResult = Check.UNCHECKED;

    /** The code runner's own JSON: every case with what was expected and what came out. */
    @Column(name = "check_details", columnDefinition = "TEXT")
    private String checkDetails;

    @Column(name = "check_asked_at")
    private Instant checkAskedAt;

    void askForCheck() {
        boolean canRun = !assignment.getChecks().isEmpty() && assignment.getSolution() != null;
        checkResult = canRun ? Check.WAITING : Check.UNCHECKED;
        checkDetails = null;
        // The database keeps microseconds; the checker finds its request again by this moment.
        checkAskedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
