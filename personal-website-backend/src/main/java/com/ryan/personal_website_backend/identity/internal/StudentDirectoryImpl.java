package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class StudentDirectoryImpl implements StudentDirectory {

    private final StudentRepo studentRepo;
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetService passwordReset;

    @Override
    public Optional<StudentRef> findById(UUID studentId) {
        return studentRepo.findWithUserById(studentId).map(StudentDirectoryImpl::toRef);
    }

    @Override
    public StudentRef require(UUID studentId) {
        return findById(studentId).orElseThrow(() -> new NotFoundException("Student not found."));
    }

    @Override
    public Optional<StudentRef> findByEmail(String email) {
        return studentRepo.findByUser_Email(email).map(StudentDirectoryImpl::toRef);
    }

    @Override
    public Optional<StudentRef> findByEmailIgnoringCase(String email) {
        return studentRepo.findByUser_EmailIgnoreCase(email.trim()).map(StudentDirectoryImpl::toRef);
    }

    @Override
    public StudentRef requireByEmail(String email) {
        return findByEmail(email)
                .orElseThrow(() -> new NotFoundException("No student profile exists for this account."));
    }

    @Override
    public Map<UUID, StudentRef> findAllById(Collection<UUID> studentIds) {
        if (studentIds.isEmpty()) return Map.of();
        return studentRepo.findWithUserByIdIn(studentIds).stream()
                .map(StudentDirectoryImpl::toRef)
                .collect(Collectors.toMap(StudentRef::id, Function.identity()));
    }

    @Override
    public Page<StudentRef> search(String query, Pageable pageable) {
        String normalized = query == null ? "" : query.trim().toLowerCase();
        return studentRepo.search(normalized, pageable).map(StudentDirectoryImpl::toRef);
    }

    @Override
    @Transactional
    public StudentRef register(String name, String email, String rawPassword) {
        return toRef(createStudentAccount(name, email, rawPassword, Role.STUDENT));
    }

    @Override
    @Transactional
    public StudentRef invite(String name, String email, boolean arabic) {
        passwordReset.requireEmail();
        Student student = createStudentAccount(name, email, UUID.randomUUID() + "" + UUID.randomUUID(), Role.STUDENT);
        userRepo.flush();
        passwordReset.welcome(student.getUser(), arabic);
        return toRef(student);
    }

    /** Shared by self-registration, admin creation and the admin bootstrap. */
    @Transactional
    Student createStudentAccount(String name, String email, String rawPassword, Role role) {
        String normalizedEmail = email.trim();
        if (userRepo.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = new User(normalizedEmail, passwordEncoder.encode(rawPassword), role);
        Student student = new Student();
        student.setName(name.trim());
        student.setUser(user);
        user.setStudent(student);
        userRepo.save(user);
        return student;
    }

    @Override
    @Transactional
    public void delete(UUID studentId) {
        Student student = studentRepo.findWithUserById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found."));
        if (student.getUser().isAdmin()) {
            throw new ConflictException("The administrator account cannot be deleted.");
        }
        userRepo.delete(student.getUser());
    }

    @Override
    public long count() {
        return studentRepo.count();
    }

    @Override
    public long countJoinedSince(Instant since) {
        return studentRepo.countByCreateTimeAfter(Timestamp.from(since));
    }

    static StudentRef toRef(Student student) {
        User user = student.getUser();
        return new StudentRef(
                student.getId(),
                student.getName(),
                user.getEmail(),
                student.getCreateTime() == null ? null : student.getCreateTime().toInstant(),
                user.isAdmin()
        );
    }
}
