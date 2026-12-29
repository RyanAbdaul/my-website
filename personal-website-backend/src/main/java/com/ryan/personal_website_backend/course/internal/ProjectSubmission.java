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

import java.time.Instant;
import java.util.UUID;

/** One attempt at the project of a course. An approved one beats the boss. */
@Entity
@Table(name = "project_submissions")
@Getter
@Setter
@NoArgsConstructor
class ProjectSubmission {

    @Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false, updatable = false)
    private CourseProject project;

    @Column(name = "student_id", nullable = false, updatable = false)
    private UUID studentId;

    @Column(name = "repo_url", nullable = false)
    private String repoUrl;

    @Column(name = "live_url")
    private String liveUrl;

    @Column(name = "student_note", columnDefinition = "TEXT")
    private String studentNote;

    /** The same three as for an assignment. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AssignmentSubmission.Status status = AssignmentSubmission.Status.PENDING;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    /** The boss the course had when this was approved. Null when it had none, and while it isn't approved. */
    @Column(name = "beaten_boss")
    private String beatenBoss;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "reviewed_at")
    private Instant reviewedAt;
}
