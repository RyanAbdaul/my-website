package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.freelance.ServiceUpdate;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** What the client ticked: a bigger server, extras, or something in their own words. */
record ChangeRequest(@Size(max = 32) String plan, @Size(max = 30) Set<@Size(max = 32) String> extras, @Size(max = 5000) String note) {
}

/** Prices in pounds; at least the title is needed, because an offer can be free. */
record OfferRequest(@NotBlank @Size(max = 200) String title, @Size(max = 5000) String text,
                    @DecimalMin("0") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal once,
                    @DecimalMin("0") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal monthly) {
}

record ChangeAnswer(boolean accept) {
}

record ChangeMove(@NotNull ChangeStatus status) {
}

/**
 * @param dueNow  what has to be paid once it is accepted
 * @param monthly what the whole project then costs each month
 */
record ChangePreview(List<LineView> lines, BigDecimal dueNow, BigDecimal monthly) {
}

/** {@code dueNow} and {@code monthly} are null once it is decided. */
record ChangeView(UUID id, boolean fromClient, ChangeStatus status, String title, String note, String plan, List<LineView> lines,
                  BigDecimal dueNow, BigDecimal monthly, Instant createdAt) {
}

/** Adding to a project after it started. The project's lines are always what the client has now. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ProjectChanges {

    private static final int MOST_OPEN = 10;
    /** A line with its own title instead of a known code. */
    private static final String OFFER = "OFFER";

    private final ServiceRequestRepo requests;
    private final ServiceChangeRepo changes;
    private final PriceList prices;
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    List<ChangeView> list(UUID requestId) {
        ServiceRequest request = request(requestId);
        return changes.findByRequestIdOrderByCreatedAtDesc(requestId).stream().map(change -> {
            boolean open = change.getStatus() == ChangeStatus.REQUESTED || change.getStatus() == ChangeStatus.OFFERED;
            Cost preview = open ? preview(request, change.getLines()) : new Cost(null, null);
            return new ChangeView(change.getId(), change.isFromClient(), change.getStatus(), change.getTitle(), change.getNote(),
                    change.getPlan(), prices.named(change.getLines()), preview.dueNow(), preview.monthly(), change.getCreatedAt());
        }).toList();
    }

    // ------------------------------------------------------------ the client

    ChangePreview preview(UUID requestId, ChangeRequest asked) {
        ServiceRequest request = request(requestId);
        List<PriceLine> lines = lines(request, asked);
        Cost cost = preview(request, lines);
        return new ChangePreview(prices.named(lines), cost.dueNow(), cost.monthly());
    }

    @Transactional
    void ask(UUID requestId, ChangeRequest asked) {
        ServiceRequest request = open(requestId);
        List<PriceLine> lines = lines(request, asked);
        ActivityNote.about(request.getFullName());
        String note = asked.note() == null || asked.note().isBlank() ? null : asked.note().trim();
        if (lines.isEmpty() && note == null) throw new BadRequestException("Choose something to add first.");
        if (changes.countByRequestIdAndStatus(requestId, ChangeStatus.REQUESTED) >= MOST_OPEN) {
            throw new ConflictException("You have many open requests. Wait for my answer first.");
        }
        ServiceChange change = new ServiceChange();
        change.setRequestId(requestId);
        change.setFromClient(true);
        change.setStatus(ChangeStatus.REQUESTED);
        change.setNote(note);
        if (lines.stream().anyMatch(line -> line.code().equals(PriceList.SERVER))) change.setPlan(asked.plan());
        change.getLines().addAll(lines);
        changes.save(change);
        events.publishEvent(new ServiceUpdate(requestId, request.getFullName() + " wants to add something", describe(change, prices.named(change.getLines()))));
    }

    /** A yes or no to an offer. The client can also take back their own request. */
    @Transactional
    void answer(UUID requestId, UUID changeId, boolean accept) {
        ServiceRequest request = open(requestId);
        ServiceChange change = change(requestId, changeId);
        ActivityNote.about(request.getFullName() + (accept ? ": yes" : ": no"));
        boolean offered = change.getStatus() == ChangeStatus.OFFERED;
        if (!offered && (accept || change.getStatus() != ChangeStatus.REQUESTED)) throw decided();
        if (accept) start(request, change);
        else change.setStatus(ChangeStatus.DECLINED);
        if (offered) {
            events.publishEvent(new ServiceUpdate(requestId, request.getFullName() + (accept ? " accepted your offer" : " said no to your offer"), change.getTitle()));
        }
    }

    // ------------------------------------------------------------ admin

    @Transactional
    void offer(UUID requestId, OfferRequest offer) {
        ActivityNote.about(open(requestId).getFullName());
        saveOffer(requestId, offer);
    }

    /** To the newest project of every client, so nobody gets it twice. Returns how many got it. */
    @Transactional
    int offerToEveryone(OfferRequest offer) {
        List<UUID> newest = jdbc.queryForList("""
                SELECT DISTINCT ON (phone) id FROM service_requests
                WHERE deleted_at IS NULL AND status <> 'DECLINED' ORDER BY phone, created_at DESC""", UUID.class);
        newest.forEach(id -> saveOffer(id, offer));
        ActivityNote.about(offer.title().trim());
        return newest.size();
    }

    /** Answers a request with a price; the client then says yes or no. */
    @Transactional
    void price(UUID requestId, UUID changeId, OfferRequest offer) {
        ActivityNote.about(open(requestId).getFullName());
        ServiceChange change = change(requestId, changeId);
        if (change.getStatus() != ChangeStatus.REQUESTED) throw decided();
        change.setTitle(offer.title().trim());
        change.getLines().addAll(lines(offer));
        change.setStatus(ChangeStatus.OFFERED);
    }

    @Transactional
    void move(UUID requestId, UUID changeId, ChangeStatus to) {
        ServiceRequest request = request(requestId);
        ActivityNote.about(request.getFullName());
        ServiceChange change = change(requestId, changeId);
        ChangeStatus from = change.getStatus();
        if (from == ChangeStatus.REQUESTED && to == ChangeStatus.BUILDING) {
            start(request, change);
        } else if (from == ChangeStatus.BUILDING && to == ChangeStatus.DELIVERED
                || (from == ChangeStatus.REQUESTED || from == ChangeStatus.OFFERED) && to == ChangeStatus.DECLINED) {
            change.setStatus(to);
        } else {
            throw decided();
        }
    }

    // ------------------------------------------------------------ helpers

    /** From now on the client has it, and owes it. */
    private void start(ServiceRequest request, ServiceChange change) {
        BigDecimal due = preview(request, change.getLines()).dueNow();
        List<PriceLine> after = PriceList.merge(request.getService(), request.getLines(), change.getLines());
        request.getLines().clear();
        request.getLines().addAll(after);
        if (change.getPlan() != null) request.setPlan(change.getPlan());
        BigDecimal total = (request.getAmountDue() == null ? BigDecimal.ZERO : request.getAmountDue()).add(due);
        request.setAmountDue(total.signum() > 0 ? total : null);
        change.setStatus(ChangeStatus.BUILDING);
    }

    private record Cost(BigDecimal dueNow, BigDecimal monthly) {
    }

    private static Cost preview(ServiceRequest request, List<PriceLine> added) {
        List<PriceLine> after = PriceList.merge(request.getService(), request.getLines(), added);
        BigDecimal more = PriceList.sum(after, Period.MONTH).subtract(PriceList.sum(request.getLines(), Period.MONTH));
        // A cheaper month counts from the next one; it isn't money back.
        BigDecimal due = more.max(BigDecimal.ZERO).add(PriceList.sum(added, Period.ONCE)).add(PriceList.sum(added, Period.YEAR));
        return new Cost(due, PriceList.sum(after, Period.MONTH));
    }

    private List<PriceLine> lines(ServiceRequest request, ChangeRequest asked) {
        return PriceList.additions(prices.offers(request.getPlan()).withFree(Catalogue.codes(request.getFreeExtras())), request, asked.plan(), asked.extras() == null ? Set.of() : asked.extras());
    }

    private void saveOffer(UUID requestId, OfferRequest offer) {
        ServiceChange change = new ServiceChange();
        change.setRequestId(requestId);
        change.setStatus(ChangeStatus.OFFERED);
        change.setTitle(offer.title().trim());
        change.setNote(offer.text() == null || offer.text().isBlank() ? null : offer.text().trim());
        change.getLines().addAll(lines(offer));
        changes.save(change);
    }

    private static List<PriceLine> lines(OfferRequest offer) {
        List<PriceLine> lines = new ArrayList<>();
        if (offer.monthly() != null && offer.monthly().signum() > 0) lines.add(new PriceLine(OFFER, Period.MONTH, offer.monthly(), offer.title().trim()));
        if (offer.once() != null && offer.once().signum() > 0) lines.add(new PriceLine(OFFER, Period.ONCE, offer.once(), offer.title().trim()));
        return lines;
    }

    private static String describe(ServiceChange change, List<LineView> lines) {
        List<String> parts = new ArrayList<>();
        if (change.getPlan() != null) parts.add("the " + change.getPlan().toLowerCase(Locale.ROOT) + " server");
        lines.stream().filter(line -> !line.code().equals(PriceList.SERVER) && !line.code().equals(PriceList.SETUP)).map(LineView::en).forEach(parts::add);
        if (change.getNote() != null) parts.add("“" + (change.getNote().length() > 120 ? change.getNote().substring(0, 119) + "…" : change.getNote()) + "”");
        return String.join(", ", parts);
    }

    private ServiceRequest request(UUID id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("Request not found."));
    }

    private ServiceRequest open(UUID id) {
        ServiceRequest request = request(id);
        if (request.getStatus() == RequestStatus.DECLINED) throw new ConflictException("This project is closed.");
        return request;
    }

    private ServiceChange change(UUID requestId, UUID changeId) {
        return changes.lock(changeId, requestId).orElseThrow(() -> new NotFoundException("This isn't here any more."));
    }

    private static ConflictException decided() {
        return new ConflictException("This was already decided.");
    }
}
