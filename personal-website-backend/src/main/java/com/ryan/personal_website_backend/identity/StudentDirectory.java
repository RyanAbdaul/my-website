package com.ryan.personal_website_backend.identity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Public API of the identity module for looking up and managing students. */
public interface StudentDirectory {

    Optional<StudentRef> findById(UUID studentId);

    /** Throws {@code NotFoundException} when the student does not exist. */
    StudentRef require(UUID studentId);

    /** Empty when the account has no student profile. */
    Optional<StudentRef> findByEmail(String email);

    /** However the capitals are written. */
    Optional<StudentRef> findByEmailIgnoringCase(String email);

    /** Resolves the student behind an authenticated principal (its email). */
    StudentRef requireByEmail(String email);

    Map<UUID, StudentRef> findAllById(Collection<UUID> studentIds);

    /** Case-insensitive search over name and email; blank query lists everyone, newest first. */
    Page<StudentRef> search(String query, Pageable pageable);

    StudentRef register(String name, String email, String rawPassword);

    /**
     * Makes an account with a password that nobody knows, and emails the student a link to choose their own.
     * Refused when the site can't send email, because the student could never get in.
     */
    StudentRef invite(String name, String email, boolean arabic);

    /** Deletes the account and, through database cascades, everything that belongs to it. */
    void delete(UUID studentId);

    long count();

    long countJoinedSince(Instant since);
}
