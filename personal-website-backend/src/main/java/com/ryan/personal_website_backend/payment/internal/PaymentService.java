package com.ryan.personal_website_backend.payment.internal;

import com.ryan.personal_website_backend.course.AccessSource;
import com.ryan.personal_website_backend.course.CourseAccess;
import com.ryan.personal_website_backend.course.CourseCatalog;
import com.ryan.personal_website_backend.course.CourseSummary;
import com.ryan.personal_website_backend.course.PathOffer;
import com.ryan.personal_website_backend.course.PathSales;
import com.ryan.personal_website_backend.freelance.ServiceBill;
import com.ryan.personal_website_backend.freelance.ServiceBilling;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.payment.PaymentMethod;
import com.ryan.personal_website_backend.payment.PaymentQueries;
import com.ryan.personal_website_backend.payment.PaymentReviewed;
import com.ryan.personal_website_backend.payment.PaymentStats;
import com.ryan.personal_website_backend.payment.PaymentStatus;
import com.ryan.personal_website_backend.payment.PaymentSubmitted;
import com.ryan.personal_website_backend.payment.PaymentView;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.FileStorage;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.TodayItem;
import com.ryan.personal_website_backend.shared.TodaySource;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PaymentService implements PaymentQueries, TodaySource {

    /** Egyptian mobile numbers: 01[0125]xxxxxxxx, optionally with +20 / 0020. */
    private static final Pattern EGYPT_MOBILE = Pattern.compile("^(\\+20|0020)?0?1[0125]\\d{8}$");

    /** The upper end of the "24–48 hours" students are promised. */
    private static final Duration REVIEW_WITHIN = Duration.ofHours(48);

    private final PaymentRequestRepo repo;
    private final PaymentProperties properties;
    private final PaymentSettingsRepo settingsRepo;
    private final CourseCatalog catalog;
    private final CourseAccess access;
    private final PathSales paths;
    private final ServiceBilling services;
    private final FileStorage fileStorage;
    private final ApplicationEventPublisher events;

    // ------------------------------------------------------------ checkout

    PaymentOptionsResponse options() {
        List<PaymentMethodInfo> methods = new ArrayList<>();
        MoneySettings money = moneySettings();
        var instapay = money.instapay();
        if (instapay.offered()) {
            methods.add(new PaymentMethodInfo(PaymentMethod.INSTAPAY, "InstaPay", instapay.address(), instapay.phone(),
                    instapay.qrUrl(), instapay.name(), "Your InstaPay phone number, email or IPA address",
                    "e.g. 01012345678 or yourname@instapay",
                    "Send the exact amount with InstaPay, then upload a screenshot of the success screen."));
        }
        var vodafone = money.vodafoneCash();
        if (vodafone.offered()) {
            methods.add(new PaymentMethodInfo(PaymentMethod.VODAFONE_CASH, "Vodafone Cash", vodafone.number(), null,
                    null, vodafone.name(), "The Vodafone Cash wallet number you paid from",
                    "e.g. 01012345678",
                    "Transfer the exact amount to this wallet, then upload a screenshot of the confirmation message."));
        }
        return new PaymentOptionsResponse(properties.currency(), properties.reviewTime(), methods);
    }

    /** For a course, or for a path or package. */
    @Transactional
    MyPaymentResponse submit(StudentRef student, UUID courseId, UUID pathId, PaymentMethod method, String senderAccount,
                             String contactPhone, String note, MultipartFile receipt) {
        if ((courseId == null) == (pathId == null)) throw new BadRequestException("Choose either a course or a path.");
        PaymentRequest payment = pathId == null ? forCourse(student, courseId) : forPath(student, pathId);
        requireAvailable(method);
        payment.setStudentId(student.id());
        payment.setStudentName(student.name());
        payment.setStudentEmail(student.email());
        payment.setContactPhone(normalizePhone(contactPhone, "contact phone"));
        return send(payment, method, senderAccount, note, receipt);
    }

    private PaymentRequest forCourse(StudentRef student, UUID courseId) {
        CourseSummary course = catalog.require(courseId);
        if (!course.purchasable()) throw new BadRequestException("This course is not available for purchase.");
        if (course.free()) throw new BadRequestException("This course is free — just enroll.");
        if (!course.soldAlone()) throw new BadRequestException("This course comes with a paid path. Buy the path to open it.");
        if (access.hasAccess(student.id(), courseId)) {
            throw new ConflictException("You already have access to this course.");
        }
        if (repo.existsByStudentIdAndCourseIdAndStatus(student.id(), courseId, PaymentStatus.PENDING)) {
            throw new ConflictException("You already sent a payment for this course. We'll review it soon.");
        }

        PaymentRequest payment = new PaymentRequest();
        payment.setCourseId(course.id());
        payment.setCourseTitle(course.title());
        payment.setAmount(course.price());
        return payment;
    }

    private PaymentRequest forPath(StudentRef student, UUID pathId) {
        PathOffer path = paths.requireForSale(student.id(), pathId);
        if (repo.existsByStudentIdAndPathIdAndStatus(student.id(), pathId, PaymentStatus.PENDING)) {
            throw new ConflictException("You already sent a payment for this. We'll review it soon.");
        }
        PaymentRequest payment = new PaymentRequest();
        payment.setPathId(path.id());
        payment.setCourseTitle(path.title());
        payment.setAmount(path.price());
        return payment;
    }

    /** Clients have no account: whoever has the link of the request can pay for it. */
    ServicePaymentResponse servicePage(UUID requestId) {
        ServiceBill bill = services.bill(requestId);
        return new ServicePaymentResponse(bill.service(), bill.packageEn(), bill.packageAr(), bill.plan(), bill.amount(), properties.currency(),
                repo.findByServiceRequestIdOrderByCreatedAtDesc(requestId).stream().map(PaymentService::mine).toList());
    }

    @Transactional
    ServicePaymentResponse submitForService(UUID requestId, PaymentMethod method, String senderAccount, String note, MultipartFile receipt) {
        ServiceBill bill = services.bill(requestId);
        if (repo.existsByServiceRequestIdAndStatus(requestId, PaymentStatus.PENDING)) {
            throw new ConflictException("You already sent a payment. We'll review it soon.");
        }
        if (bill.amount() == null) throw new ConflictException("There is nothing to pay right now.");
        requireAvailable(method);

        PaymentRequest payment = new PaymentRequest();
        payment.setServiceRequestId(requestId);
        payment.setStudentName(bill.clientName());
        payment.setStudentEmail(bill.email());
        payment.setContactPhone(bill.phone());
        payment.setCourseTitle(bill.title());
        payment.setAmount(bill.amount());
        send(payment, method, senderAccount, note, receipt);
        return servicePage(requestId);
    }

    private void requireAvailable(PaymentMethod method) {
        if (method == null) throw new BadRequestException("Choose a payment method.");
        if (options().methods().stream().noneMatch(info -> info.method() == method)) {
            throw new BadRequestException("This payment method is not available right now.");
        }
    }

    /** What a payment for a course and one for a service have in common. */
    private MyPaymentResponse send(PaymentRequest payment, PaymentMethod method, String senderAccount, String note, MultipartFile receipt) {
        ActivityNote.about(payment.getCourseTitle() + ", " + payment.getAmount().stripTrailingZeros().toPlainString() + " " + properties.currency() + ", " + payment.getStudentName());
        String sender = required(senderAccount, "the account you paid from").trim();
        if (method == PaymentMethod.VODAFONE_CASH) sender = normalizePhone(sender, "Vodafone Cash number");
        if (sender.length() > 255) throw new BadRequestException("The sender account is too long.");
        payment.setCurrency(properties.currency());
        payment.setMethod(method);
        payment.setSenderAccount(sender);
        payment.setStudentNote(note == null || note.isBlank() ? null : note.trim());
        payment.setReceiptKey(fileStorage.storeImage(receipt, "payment-receipts", FileStorage.Visibility.PRIVATE));
        repo.save(payment);

        events.publishEvent(new PaymentSubmitted(payment.getId(), payment.getStudentName(), payment.getCourseTitle(),
                payment.getAmount(), payment.getCurrency(), method));
        return mine(payment);
    }

    List<MyPaymentResponse> mine(UUID studentId) {
        return repo.findByStudentIdOrderByCreatedAtDesc(studentId).stream().map(PaymentService::mine).toList();
    }

    // ------------------------------------------------------------ admin review

    PageResponse<AdminPaymentResponse> search(Set<PaymentStatus> statuses, String query, int page, int size) {
        Set<PaymentStatus> filter = statuses == null || statuses.isEmpty() ? EnumSet.allOf(PaymentStatus.class) : statuses;
        String normalized = query == null ? "" : query.trim().toLowerCase();
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                // Oldest first while waiting (fair queue), newest first otherwise.
                Sort.by(filter.equals(EnumSet.of(PaymentStatus.PENDING)) ? Sort.Direction.ASC : Sort.Direction.DESC, "createdAt"));
        return PageResponse.of(repo.search(filter, normalized, pageable), PaymentService::admin);
    }

    AdminPaymentResponse get(UUID id) {
        return admin(payment(id));
    }

    Resource receipt(UUID id) {
        return fileStorage.loadPrivate(payment(id).getReceiptKey());
    }

    /** Opens the course, or the courses of the path, for the student, or takes the money off a client's bill. */
    @Transactional
    AdminPaymentResponse approve(UUID id, ApproveRequest request) {
        PaymentRequest payment = decide(id);
        requireStatus(payment, PaymentStatus.PENDING);
        if (payment.getServiceRequestId() != null) {
            services.settle(payment.getServiceRequestId(), payment.getAmount());
        } else if (payment.getStudentId() == null || payment.getCourseId() == null && payment.getPathId() == null) {
            throw new ConflictException("The student account or the course no longer exists.");
        } else if (payment.getPathId() != null) {
            paths.give(payment.getStudentId(), payment.getPathId());
        } else {
            access.grant(payment.getStudentId(), payment.getCourseId(), AccessSource.PAYMENT);
        }
        payment.setStatus(PaymentStatus.APPROVED);
        payment.setAdminNote(request == null ? null : blankToNull(request.note()));
        payment.setReviewedAt(Instant.now());
        tell(payment);
        return admin(payment);
    }

    @Transactional
    AdminPaymentResponse reject(UUID id, RejectRequest request) {
        PaymentRequest payment = decide(id);
        requireStatus(payment, PaymentStatus.PENDING);
        payment.setStatus(PaymentStatus.REJECTED);
        payment.setAdminNote(request.reason().trim());
        payment.setReviewedAt(Instant.now());
        tell(payment);
        return admin(payment);
    }

    /**
     * Records that the money was returned. Refunding an approved payment also removes the student's access.
     */
    @Transactional
    AdminPaymentResponse markRefunded(UUID id, RefundRequest request) {
        PaymentRequest payment = decide(id);
        requireStatus(payment, PaymentStatus.REJECTED, PaymentStatus.APPROVED);
        if (payment.getStatus() == PaymentStatus.APPROVED && payment.getStudentId() != null) {
            if (payment.getPathId() != null) {
                paths.takeBack(payment.getStudentId(), payment.getPathId());
            } else if (payment.getCourseId() != null) {
                access.revoke(payment.getStudentId(), payment.getCourseId());
                paths.giveAgain(payment.getStudentId(), payment.getCourseId());
            }
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundReference(request == null ? null : blankToNull(request.reference()));
        if (request != null && request.note() != null && !request.note().isBlank()) {
            payment.setAdminNote(request.note().trim());
        }
        payment.setRefundedAt(Instant.now());
        if (payment.getReviewedAt() == null) payment.setReviewedAt(payment.getRefundedAt());
        tell(payment);
        return admin(payment);
    }

    private void tell(PaymentRequest p) {
        events.publishEvent(new PaymentReviewed(p.getStudentId(), p.getCourseId(), p.getPathId(), p.getServiceRequestId(), p.getStudentEmail(), p.getCourseTitle(), p.getStatus()));
    }

    // ------------------------------------------------------------ settings

    MoneySettings moneySettings() {
        var fromServer = new MoneySettings(
                new InstapaySettings(true, blankToNull(properties.instapay().address()), blankToNull(properties.instapay().phone()), null, blankToNull(properties.instapay().accountName())),
                new VodafoneSettings(true, blankToNull(properties.vodafoneCash().number()), blankToNull(properties.vodafoneCash().accountName())));
        return settingsRepo.findById(PaymentSettings.SINGLETON_ID).map(s -> new MoneySettings(
                new InstapaySettings(s.isInstapayOn(), s.getInstapayAddress(), s.getInstapayPhone(), s.getInstapayQrUrl(), s.isComplete() ? s.getInstapayName() : fromServer.instapay().name()),
                s.isComplete() ? new VodafoneSettings(s.isVodafoneOn(), s.getVodafoneNumber(), s.getVodafoneName()) : fromServer.vodafoneCash())).orElse(fromServer);
    }

    @Transactional
    MoneySettings updateMoneySettings(MoneySettings request) {
        PaymentSettings settings = settingsRepo.findById(PaymentSettings.SINGLETON_ID).orElseGet(PaymentSettings::new);
        String previousQr = settings.getInstapayQrUrl();
        InstapaySettings instapay = request.instapay();
        settings.setInstapayOn(instapay.on());
        settings.setInstapayAddress(blankToNull(instapay.address()));
        settings.setInstapayPhone(blankToNull(instapay.phone()) == null ? null : normalizePhone(instapay.phone(), "InstaPay phone"));
        settings.setInstapayQrUrl(blankToNull(instapay.qrUrl()));
        settings.setInstapayName(blankToNull(instapay.name()));
        VodafoneSettings vodafone = request.vodafoneCash();
        settings.setVodafoneOn(vodafone.on());
        settings.setVodafoneNumber(blankToNull(vodafone.number()) == null ? null : normalizePhone(vodafone.number(), "Vodafone Cash number"));
        settings.setVodafoneName(blankToNull(vodafone.name()));
        settings.setComplete(true);
        settings.setUpdatedAt(Instant.now());
        settingsRepo.saveAndFlush(settings);
        // An old QR code left online could still send someone's money to the wrong account.
        if (previousQr != null && !previousQr.equals(settings.getInstapayQrUrl())) fileStorage.deletePublic(previousQr);
        return moneySettings();
    }

    // ------------------------------------------------------------ PaymentQueries API

    @Override
    public List<PaymentView> forStudent(UUID studentId) {
        return repo.findByStudentIdOrderByCreatedAtDesc(studentId).stream().map(p -> new PaymentView(
                p.getId(), p.getCourseId(), p.getPathId(), p.getCourseTitle(), p.getAmount(), p.getCurrency(), p.getMethod(),
                p.getStatus(), p.getCreatedAt(), p.getReviewedAt())).toList();
    }

    @Override
    public PaymentStats stats() {
        return new PaymentStats(
                repo.countByStatus(PaymentStatus.PENDING),
                repo.countByStatus(PaymentStatus.APPROVED),
                repo.countByStatus(PaymentStatus.REJECTED),
                repo.countByStatus(PaymentStatus.REFUNDED),
                repo.sumByStatus(PaymentStatus.PENDING),
                repo.sumByStatus(PaymentStatus.APPROVED),
                repo.sumByStatusReviewedSince(PaymentStatus.APPROVED, Instant.now().minus(Duration.ofDays(30))),
                properties.currency());
    }

    /** Payments to check, and rejected ones whose money still has to go back. */
    @Override
    public List<TodayItem> today() {
        return repo.findByStatusInOrderByCreatedAtAsc(EnumSet.of(PaymentStatus.PENDING, PaymentStatus.REJECTED),
                PageRequest.of(0, LIMIT)).stream().map(p -> {
            boolean pending = p.getStatus() == PaymentStatus.PENDING;
            Instant since = pending || p.getReviewedAt() == null ? p.getCreatedAt() : p.getReviewedAt();
            String amount = p.getAmount().stripTrailingZeros().toPlainString() + " " + p.getCurrency();
            return new TodayItem(pending ? "PAYMENT" : "REFUND", p.getStudentName() + ", " + amount, p.getCourseTitle(),
                    since, since.plus(REVIEW_WITHIN), "/admin/payments/" + p.getId());
        }).toList();
    }

    // ------------------------------------------------------------ helpers

    private PaymentRequest payment(UUID id) {
        return found(repo.findById(id));
    }

    /** The same, and nobody else can decide about it until this transaction ends. */
    private PaymentRequest decide(UUID id) {
        return found(repo.lock(id));
    }

    private static PaymentRequest found(java.util.Optional<PaymentRequest> known) {
        PaymentRequest payment = known.orElseThrow(() -> new NotFoundException("Payment not found."));
        ActivityNote.about(payment.getStudentName() + ", " + payment.getCourseTitle());
        return payment;
    }

    private static void requireStatus(PaymentRequest payment, PaymentStatus... allowed) {
        for (PaymentStatus status : allowed) if (payment.getStatus() == status) return;
        throw new ConflictException("This payment is already " + payment.getStatus().name().toLowerCase() + ".");
    }

    private static String normalizePhone(String raw, String label) {
        String digits = required(raw, label).replaceAll("[\\s-]", "");
        if (!EGYPT_MOBILE.matcher(digits).matches()) {
            throw new BadRequestException("Enter a valid Egyptian mobile number for the " + label + ".");
        }
        return digits;
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new BadRequestException("Please enter " + label + ".");
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static MyPaymentResponse mine(PaymentRequest p) {
        return new MyPaymentResponse(p.getId(), p.getCourseId(), p.getPathId(), p.getCourseTitle(), p.getAmount(), p.getCurrency(),
                p.getMethod(), p.getStatus(), p.getAdminNote(), p.getCreatedAt(), p.getReviewedAt());
    }

    private static AdminPaymentResponse admin(PaymentRequest p) {
        return new AdminPaymentResponse(p.getId(), p.getStudentId(), p.getStudentName(), p.getStudentEmail(),
                p.getCourseId(), p.getPathId(), p.getServiceRequestId(), p.getCourseTitle(), p.getAmount(), p.getCurrency(), p.getMethod(),
                p.getSenderAccount(), p.getContactPhone(), p.getStudentNote(),
                "/api/admin/payments/" + p.getId() + "/receipt", p.getStatus(), p.getAdminNote(),
                p.getRefundReference(), p.getCreatedAt(), p.getReviewedAt(), p.getRefundedAt());
    }
}
