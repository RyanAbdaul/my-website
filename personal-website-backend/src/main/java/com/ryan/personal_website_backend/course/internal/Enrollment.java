package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.AccessSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.sql.Timestamp;
import java.util.UUID;

/** A student's access to a course. The student lives in the identity module, so only its id is stored. */
@Entity
@Table(name = "enrollments")
@Getter
@Setter
@NoArgsConstructor
class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AccessSource source;

    @CreationTimestamp
    @Column(name = "created_time", updatable = false)
    private Timestamp createTime;

    @CreationTimestamp
    @Column(name = "enrolled_at", updatable = false)
    private Timestamp enrolledAt;

    Enrollment(UUID studentId, Course course, AccessSource source) {
        this.studentId = studentId;
        this.course = course;
        this.source = source;
    }
}
