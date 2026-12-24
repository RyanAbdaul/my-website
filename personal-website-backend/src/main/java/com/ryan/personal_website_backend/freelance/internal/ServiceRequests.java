package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.freelance.ServiceBill;
import com.ryan.personal_website_backend.freelance.ServiceBilling;
import com.ryan.personal_website_backend.freelance.ServiceRequested;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.RateLimitExceededException;
import com.ryan.personal_website_backend.shared.TodayItem;
import com.ryan.personal_website_backend.shared.TodaySource;
import com.ryan.personal_website_backend.shared.WebLink;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** What a client fills in. {@code studentId} is null unless they are signed in. {@code plan} and {@code extras} only count for hosting. */
record RequestForm(UUID studentId, UUID packageId, ServiceKind service, String plan, Set<String> extras, String fullName, String phone, String email,
                   String description, String sampleUrl, List<MultipartFile> files) {
}

/** The prices as they were saved. The id opens the client's payment page, so only they get to see it. */
record RequestReceipt(UUID id, List<LineView> lines, BigDecimal amountDue) {
}

record RequestFileView(String name, long size, String url) {
}

record AdminRequestView(UUID id, ServiceKind service, String packageEn, String packageAr, String plan, String fullName, String phone, String email, String description,
                        String sampleUrl, BigDecimal usdToEgp, List<LineView> lines, BigDecimal amountDue, List<RequestFileView> files,
                        RequestStatus status, String adminNote, Instant createdAt, String previewUrl, String waitingFor, String included,
                        Integer changeRounds, int changeRoundsUsed, LocalDate deliveryDate, String refundRule, Instant agreedAt, boolean unanswered,
                        boolean onHold, String holdReason, int plannedUpdates, boolean late) {
}

/**
 * @param amountDue      what the client can pay now; null for nothing
 * @param onHold         null leaves the pause as it is
 * @param plannedUpdates null leaves the number as it is
 */
record RequestUpdate(@NotNull RequestStatus status, @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal amountDue,
                     @Size(max = 5000) String adminNote,
                     @Size(max = 500) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String previewUrl,
                     @Size(max = 500) String waitingFor, @Size(max = 5000) String included,
                     @Min(0) @Max(99) Integer changeRounds, @Min(0) @Max(99) Integer changeRoundsUsed,
                     LocalDate deliveryDate, @Size(max = 2000) String refundRule,
                     Boolean onHold, @Size(max = 500) String holdReason, @Min(2) @Max(40) Integer plannedUpdates) {
}

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ServiceRequests implements TodaySource, ServiceBilling {

    /** Anyone can upload here, so this also limits how much of the server's disk strangers can fill in a day. */
    private static final int MOST_PER_DAY = 40;
    private static final Duration ANSWER_WITHIN = Duration.ofHours(48);
    /** The project page says "within one working day". */
    private static final Duration REPLY_WITHIN = Duration.ofHours(24);
    private static final java.util.regex.Pattern EGYPT_MOBILE = java.util.regex.Pattern.compile("^(?:\\+20|0020)?0?(1[0125]\\d{8})$");
    private static final java.util.regex.Pattern INTERNATIONAL = java.util.regex.Pattern.compile("^(?:\\+|00)([1-9]\\d{7,14})$");
    private static final java.util.regex.Pattern EMAIL = java.util.regex.Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    private final ServiceRequestRepo repo;
    private final PriceList prices;
    private final Catalogue catalogue;
    private final ServiceMessageRepo messages;
    private final ServiceChangeRepo changes;
    private final ClientFiles files;
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    @Transactional
    RequestReceipt send(RequestForm form) {
        ServiceRequest request = new ServiceRequest();
        request.setStudentId(form.studentId());
        request.setService(form.service());
        request.setFullName(text(form.fullName(), 120, "your name"));
        request.setPhone(phone(form.phone()));
        request.setEmail(email(form.email()));
        request.setDescription(text(form.description(), 10_000, "a description"));
        request.setSampleUrl(link(form.sampleUrl()));
        Offers offers = prices.offers();
        BigDecimal fixed = null;
        if (form.packageId() != null) {
            ServicePackage chosen = catalogue.requireActive(form.packageId());
            boolean website = Set.of(ServiceKind.WEBSITE_CODE, ServiceKind.WEBSITE_HANDOVER, ServiceKind.WEBSITE_MANAGED).contains(form.service());
            if (chosen.hosted() ? !website : form.service() != ServiceKind.CUSTOM) throw new BadRequestException("Choose a service.");
            request.setPackageEn(chosen.titleEn());
            request.setPackageAr(chosen.titleAr());
            request.setFreeExtras(String.join(",", chosen.free()));
            offers = offers.withFree(chosen.free());
            fixed = chosen.price();
        } else if (form.service() == ServiceKind.CUSTOM) {
            throw new BadRequestException("Choose a service.");
        }
        request.getLines().addAll(PriceList.quote(offers, form.service(), form.plan(), form.extras()));
        if (fixed != null) request.getLines().add(new PriceLine(PriceList.WORK, Period.ONCE, fixed));
        if (!request.getLines().isEmpty()) {
            if (request.getLines().getFirst().code().equals(PriceList.SERVER)) request.setPlan(form.plan());
            request.setUsdToEgp(offers.usdToEgp());
            // The first payment: the first month, and everything that is paid once or once a year.
            BigDecimal first = request.getLines().stream().map(PriceLine::egp).reduce(BigDecimal.ZERO, BigDecimal::add);
            request.setAmountDue(first.signum() > 0 ? first : null);
        }
        Long today = jdbc.queryForObject("SELECT COUNT(*) FROM service_requests WHERE created_at > now() - interval '1 day'", Long.class);
        if (today != null && today >= MOST_PER_DAY) throw new RateLimitExceededException("Too many requests, please try again later.");

        request.getFiles().addAll(files.store(form.files()));
        repo.save(request);
        ActivityNote.about(request.getFullName() + ", " + ServiceNames.wish(request));
        events.publishEvent(new ServiceRequested(request.getId(), request.getFullName(), ServiceNames.wish(request)));
        return new RequestReceipt(request.getId(), prices.named(request.getLines()), request.getAmountDue());
    }

    // ------------------------------------------------------------ admin

    PageResponse<AdminRequestView> list(RequestStatus status, int page) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), 20, Sort.by(Sort.Direction.DESC, "createdAt"));
        Set<UUID> unanswered = unanswered();
        return PageResponse.of(status == null ? repo.findAll(pageable) : repo.findByStatus(status, pageable), r -> view(r, unanswered.contains(r.getId())));
    }

    AdminRequestView get(UUID id) {
        return view(request(id), unanswered().contains(id));
    }

    @Transactional
    AdminRequestView update(UUID id, RequestUpdate update) {
        ServiceRequest request = request(id);
        request.setStatus(update.status());
        request.setAmountDue(update.amountDue());
        request.setAdminNote(blankToNull(update.adminNote()));
        request.setPreviewUrl(blankToNull(update.previewUrl()));
        request.setWaitingFor(blankToNull(update.waitingFor()));
        if (update.onHold() != null) {
            request.setOnHold(update.onHold());
            request.setHoldReason(update.onHold() ? blankToNull(update.holdReason()) : null);
        }
        if (update.plannedUpdates() != null) request.setPlannedUpdates(update.plannedUpdates());
        List<Object> before = terms(request);
        request.setIncluded(blankToNull(update.included()));
        request.setChangeRounds(update.changeRounds());
        request.setDeliveryDate(update.deliveryDate());
        request.setRefundRule(blankToNull(update.refundRule()));
        request.setChangeRoundsUsed(update.changeRoundsUsed() == null ? 0 : update.changeRoundsUsed());
        // A yes only counts for the words it was given to.
        if (!before.equals(terms(request))) request.setAgreedAt(null);
        return get(id);
    }

    @Transactional
    void delete(UUID id) {
        request(id).setDeletedAt(Instant.now());
    }

    ResponseEntity<Resource> file(UUID id, int index) {
        return files.download(request(id).getFiles(), index);
    }

    /** New requests, and projects where the client's last words have no answer. */
    long waiting() {
        Set<UUID> waiting = unanswered();
        waiting.retainAll(repo.findAllById(waiting).stream().map(ServiceRequest::getId).toList());
        repo.findByStatusOrderByCreatedAtAsc(RequestStatus.NEW, Pageable.unpaged()).forEach(r -> waiting.add(r.getId()));
        return waiting.size();
    }

    /** Projects where a client wrote or wants to add something, and got no answer yet. */
    private Set<UUID> unanswered() {
        Set<UUID> ids = new HashSet<>(messages.findRequestsWaitingForAnAnswer());
        ids.addAll(changes.findRequestsWith(ChangeStatus.REQUESTED));
        return ids;
    }

    @Override
    public List<TodayItem> today() {
        List<TodayItem> items = new ArrayList<>(repo.findByStatusOrderByCreatedAtAsc(RequestStatus.NEW, PageRequest.of(0, LIMIT)).stream()
                .map(r -> new TodayItem("SERVICE_REQUEST", r.getFullName(), "Wants " + ServiceNames.wish(r), r.getCreatedAt(),
                        r.getCreatedAt().plus(ANSWER_WITHIN), link(r.getId()))).toList());
        items.addAll(jdbc.query("""
                SELECT r.id, r.full_name, MIN(m.created_at) AS since, BOOL_OR(m.problem) AS problem
                FROM service_messages m JOIN service_requests r ON r.id = m.request_id
                WHERE m.from_client AND NOT m.answered AND r.deleted_at IS NULL AND r.status <> 'NEW'
                GROUP BY r.id, r.full_name ORDER BY since LIMIT ?""", (row, n) -> {
            Instant since = row.getTimestamp("since").toInstant();
            boolean problem = row.getBoolean("problem");
            return new TodayItem(problem ? "CLIENT_PROBLEM" : "CLIENT_MESSAGE", row.getString("full_name"),
                    problem ? "Reported a problem" : "Waits for your answer", since, since.plus(REPLY_WITHIN), link(row.getObject("id", UUID.class)));
        }, LIMIT));
        items.addAll(jdbc.query("""
                SELECT r.id, r.full_name, MIN(c.created_at) AS since FROM service_changes c JOIN service_requests r ON r.id = c.request_id
                WHERE c.status = 'REQUESTED' AND r.deleted_at IS NULL AND r.status <> 'NEW'
                GROUP BY r.id, r.full_name ORDER BY since LIMIT ?""", (row, n) -> {
            Instant since = row.getTimestamp("since").toInstant();
            return new TodayItem("CLIENT_CHANGE", row.getString("full_name"), "Wants to add something", since, since.plus(REPLY_WITHIN), link(row.getObject("id", UUID.class)));
        }, LIMIT));
        return items;
    }

    private static String link(UUID id) {
        return "/admin/requests/" + id;
    }

    // ------------------------------------------------------------ payments

    @Override
    public ServiceBill bill(UUID requestId) {
        ServiceRequest r = repo.findById(requestId).orElseThrow(() -> new NotFoundException("Request not found."));
        String title = ServiceNames.title(r) + (r.getPlan() == null ? "" : ", " + r.getPlan().toLowerCase(Locale.ROOT) + " plan");
        return new ServiceBill(r.getId(), r.getFullName(), r.getEmail(), r.getPhone(), r.getService().name(), r.getPackageEn(), r.getPackageAr(), r.getPlan(), title,
                r.payable());
    }

    @Override
    @Transactional
    public void settle(UUID requestId, BigDecimal paid) {
        repo.findById(requestId).filter(r -> r.getAmountDue() != null).ifPresent(r -> {
            BigDecimal left = r.getAmountDue().subtract(paid);
            r.setAmountDue(left.signum() > 0 ? left : null);
        });
    }

    // ------------------------------------------------------------ helpers

    private ServiceRequest request(UUID id) {
        ServiceRequest request = repo.findById(id).orElseThrow(() -> new NotFoundException("Request not found."));
        ActivityNote.about(request.getFullName());
        return request;
    }

    private static List<Object> terms(ServiceRequest r) {
        return Arrays.asList(r.getIncluded(), r.getChangeRounds(), r.getDeliveryDate(), r.getRefundRule());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private AdminRequestView view(ServiceRequest r, boolean unanswered) {
        List<RequestFileView> files = new ArrayList<>();
        for (RequestFile file : r.getFiles()) {
            files.add(new RequestFileView(file.name(), file.size(), "/api/admin/service-requests/" + r.getId() + "/files/" + files.size()));
        }
        return new AdminRequestView(r.getId(), r.getService(), r.getPackageEn(), r.getPackageAr(), r.getPlan(), r.getFullName(), r.getPhone(), r.getEmail(), r.getDescription(),
                r.getSampleUrl(), r.getUsdToEgp(), prices.named(r.getLines()), r.getAmountDue(), files, r.getStatus(), r.getAdminNote(), r.getCreatedAt(),
                r.getPreviewUrl(), r.getWaitingFor(), r.getIncluded(), r.getChangeRounds(), r.getChangeRoundsUsed(), r.getDeliveryDate(),
                r.getRefundRule(), r.getAgreedAt(), unanswered, r.isOnHold(), r.getHoldReason(), r.getPlannedUpdates(), r.late());
    }

    private static String text(String value, int longest, String label) {
        if (value == null || value.isBlank()) throw new BadRequestException("Please enter " + label + ".");
        if (value.trim().length() > longest) throw new BadRequestException("This text is too long.");
        return value.trim();
    }

    /** Always stored with the country code, which is what WhatsApp links need. Arabic digits are fine. */
    static String phone(String value) {
        StringBuilder digits = new StringBuilder();
        for (char c : (value == null ? "" : value).toCharArray()) {
            if (Character.isDigit(c)) digits.append(Character.digit(c, 10));
            else if (c == '+') digits.append(c);
            else if (" -().\u200e\u200f\u00a0".indexOf(c) < 0) digits.append('x');
        }
        var egypt = EGYPT_MOBILE.matcher(digits);
        if (egypt.matches()) return "+20" + egypt.group(1);
        var abroad = INTERNATIONAL.matcher(digits);
        if (abroad.matches()) return "+" + abroad.group(1);
        throw new BadRequestException("Enter a valid phone number. Outside Egypt, start with the country code.");
    }

    private static String email(String value) {
        String email = value == null ? "" : value.trim();
        if (email.length() > 255 || !EMAIL.matcher(email).matches()) throw new BadRequestException("Enter a valid email address.");
        return email;
    }

    private static String link(String value) {
        if (value == null || value.isBlank()) return null;
        String link = value.trim();
        if (link.length() > 500 || !link.matches(WebLink.PATTERN)) throw new BadRequestException("The link must start with https://");
        return link;
    }
}
