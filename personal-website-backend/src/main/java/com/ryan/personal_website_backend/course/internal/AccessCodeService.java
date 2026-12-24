package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.course.AccessSource;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Free-access codes: the admin creates them, students redeem them to unlock a course. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class AccessCodeService {

    // No 0/O/1/I to avoid typos when codes are read aloud or copied from images.
    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccessCodeRepo accessCodeRepo;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;

    List<AccessCodeResponse> list() {
        Instant now = Instant.now();
        return accessCodeRepo.findAllByOrderByCreatedAtDesc().stream().map(code -> response(code, now)).toList();
    }

    @Transactional
    AccessCodeResponse create(AccessCodeRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? generateUniqueCode() : request.code().trim().toUpperCase(Locale.ROOT);
        if (accessCodeRepo.existsByCodeIgnoreCase(code)) throw new ConflictException("This code already exists.");
        AccessCode accessCode = new AccessCode();
        accessCode.setCode(code);
        accessCode.setCourse(catalog.require(request.courseId(), true));
        accessCode.setMaxRedemptions(request.maxRedemptions());
        accessCode.setExpiresAt(request.expiresAt());
        accessCode.setNote(request.note() == null || request.note().isBlank() ? null : request.note().trim());
        return response(accessCodeRepo.save(accessCode), Instant.now());
    }

    @Transactional
    AccessCodeResponse setActive(UUID id, boolean active) {
        AccessCode code = accessCodeRepo.findById(id).orElseThrow(() -> new NotFoundException("Code not found."));
        code.setActive(active);
        return response(code, Instant.now());
    }

    @Transactional
    void delete(UUID id) {
        accessCodeRepo.deleteById(id);
    }

    @Transactional
    RedeemResponse redeem(UUID studentId, String rawCode) {
        ActivityNote.about(rawCode.trim());
        AccessCode code = accessCodeRepo.lockByCode(rawCode.trim())
                .filter(candidate -> candidate.isUsable(Instant.now()))
                .orElseThrow(() -> new BadRequestException("This code is invalid or has expired."));
        Course course = code.getCourse();
        if (enrollments.hasAccess(studentId, course.getId())) {
            throw new ConflictException("You already have access to this course.");
        }
        ActivityNote.about(course.getTitle() + ", " + code.getCode());
        code.setRedemptions(code.getRedemptions() + 1);
        enrollments.grant(studentId, course.getId(), AccessSource.ACCESS_CODE);
        return new RedeemResponse(course.getId(), course.getTitle());
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder code = new StringBuilder("BASH-");
            for (int i = 0; i < 8; i++) {
                if (i == 4) code.append('-');
                code.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
            }
            if (!accessCodeRepo.existsByCodeIgnoreCase(code.toString())) return code.toString();
        }
        throw new IllegalStateException("Could not generate a unique code.");
    }

    private static AccessCodeResponse response(AccessCode code, Instant now) {
        return new AccessCodeResponse(code.getId(), code.getCode(), code.getCourse().getId(),
                code.getCourse().getTitle(), code.getMaxRedemptions(), code.getRedemptions(), code.getExpiresAt(),
                code.getNote(), code.isActive(), code.isUsable(now), code.getCreatedAt());
    }
}
