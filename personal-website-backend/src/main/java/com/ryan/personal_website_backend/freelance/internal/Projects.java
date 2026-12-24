package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.freelance.ServiceUpdate;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.ConflictException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What was agreed. {@code agreedAt} is null until the client says yes. */
record Terms(String included, Integer changeRounds, int changeRoundsUsed, LocalDate deliveryDate, String refundRule, Instant agreedAt) {
}

record MessageView(UUID id, boolean fromClient, boolean problem, String body, boolean answered, Instant createdAt, List<RequestFileView> files) {
}

/**
 * What a client sees. Without their name, phone or email, because the link can be passed on.
 *
 * @param terms     null until the admin wrote them
 * @param inAccount whether the account that sent it lists it too
 * @param updates   what is done so far, the newest first
 * @param lockedAmount what there will be to pay after their yes; null when it is open, or not known yet
 */
record ProjectView(ServiceKind service, String packageEn, String packageAr, String plan, RequestStatus status, Instant createdAt, String description, List<LineView> lines,
                   String previewUrl, String waitingFor, Terms terms, List<MessageView> messages, List<ChangeView> changes, List<String> freeExtras, boolean inAccount,
                   boolean onHold, String holdReason, int plannedUpdates, List<UpdateView> updates, PaymentDoor payment, BigDecimal lockedAmount) {
}

/**
 * A project in the list of the account it was sent from.
 *
 * @param toAgree    the terms wait for a yes
 * @param offers     how many offers wait for an answer
 * @param newMessage the last word in the conversation is the admin's
 */
record MyProject(UUID id, ServiceKind service, String packageEn, String packageAr, String plan, RequestStatus status, Instant createdAt, String waitingFor, boolean toAgree, BigDecimal amountDue,
                 long offers, boolean newMessage, boolean onHold) {
}

/** The page behind a client's private link, and the conversation on it. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class Projects {

    private static final int LONGEST = 5_000;
    /** For one project. Enough for a lively conversation, not for a script. */
    private static final int MOST_MESSAGES_PER_DAY = 50;
    /** For all clients together, so strangers can't fill the server's disk. */
    private static final long MOST_BYTES_PER_DAY = 1024L * 1024 * 1024;

    private final ServiceRequestRepo requests;
    private final ServiceMessageRepo messages;
    private final ServiceChangeRepo changeRepo;
    private final ProjectChanges changes;
    private final ProjectUpdates updates;
    private final ClientFiles files;
    private final PriceList prices;
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    // ------------------------------------------------------------ the client

    ProjectView project(UUID id) {
        ServiceRequest r = request(id);
        Terms terms = r.getIncluded() == null ? null
                : new Terms(r.getIncluded(), r.getChangeRounds(), r.getChangeRoundsUsed(), r.getDeliveryDate(), r.getRefundRule(), r.getAgreedAt());
        return new ProjectView(r.getService(), r.getPackageEn(), r.getPackageAr(), r.getPlan(), r.getStatus(), r.getCreatedAt(), r.getDescription(), prices.named(r.getLines()),
                r.getPreviewUrl(), r.getWaitingFor(), terms, messages(id), changes.list(id), Catalogue.codes(r.getFreeExtras()), r.getStudentId() != null,
                r.isOnHold(), r.getHoldReason(), r.getPlannedUpdates(), updates.list(id), r.paymentDoor(), r.paymentDoor() == PaymentDoor.LOCKED ? r.getAmountDue() : null);
    }

    List<MyProject> mine(UUID studentId) {
        return requests.findByStudentIdOrderByCreatedAtDesc(studentId).stream().map(r -> {
            boolean open = r.getStatus() != RequestStatus.DECLINED;
            return new MyProject(r.getId(), r.getService(), r.getPackageEn(), r.getPackageAr(), r.getPlan(), r.getStatus(), r.getCreatedAt(), r.getWaitingFor(),
                    open && r.getIncluded() != null && r.getAgreedAt() == null, r.payable(),
                    open ? changeRepo.countByRequestIdAndStatus(r.getId(), ChangeStatus.OFFERED) : 0,
                    messages.findFirstByRequestIdOrderByCreatedAtDesc(r.getId()).map(m -> !m.isFromClient()).orElse(false), r.isOnHold());
        }).toList();
    }

    @Transactional
    ProjectView write(UUID id, String body, boolean problem, List<MultipartFile> attachments) {
        ServiceRequest request = request(id);
        Long today = jdbc.queryForObject("SELECT COUNT(*) FROM service_messages WHERE request_id = ? AND from_client AND created_at > now() - interval '1 day'", Long.class, id);
        Long bytes = attachments.isEmpty() ? 0L : jdbc.queryForObject("""
                SELECT COALESCE(SUM(f.file_size), 0) FROM service_message_files f JOIN service_messages m ON m.id = f.message_id
                WHERE m.from_client AND m.created_at > now() - interval '1 day'""", Long.class);
        if ((today != null && today >= MOST_MESSAGES_PER_DAY) || (bytes != null && bytes >= MOST_BYTES_PER_DAY)) {
            throw new RateLimitExceededException("Too many requests, please try again later.");
        }
        ActivityNote.about(request.getFullName() + (problem ? ", a problem" : ""));
        ServiceMessage message = save(id, true, problem, body, attachments);
        events.publishEvent(new ServiceUpdate(id, request.getFullName() + (problem ? " reported a problem" : " wrote to you"), shorten(message.getBody())));
        return project(id);
    }

    /** The client says yes to what the page shows. */
    @Transactional
    ProjectView agree(UUID id) {
        ServiceRequest request = request(id);
        ActivityNote.about(request.getFullName());
        if (request.getIncluded() == null || request.getStatus() == RequestStatus.DECLINED) throw new ConflictException("There is nothing to agree to yet.");
        if (request.getAgreedAt() == null) {
            request.setAgreedAt(Instant.now());
            if (request.getStatus() == RequestStatus.NEW || request.getStatus() == RequestStatus.CONTACTED) request.setStatus(RequestStatus.AGREED);
            events.publishEvent(new ServiceUpdate(id, request.getFullName() + " agreed to the terms", "You can start."));
        }
        return project(id);
    }

    ResponseEntity<Resource> file(UUID id, UUID messageId, int index) {
        request(id);
        ServiceMessage message = messages.findByIdAndRequestId(messageId, id).orElseThrow(() -> new NotFoundException("File not found."));
        return files.download(message.getFiles(), index);
    }

    // ------------------------------------------------------------ admin

    List<MessageView> messages(UUID id) {
        return messages.findByRequestIdOrderByCreatedAtAsc(id).stream().map(Projects::view).toList();
    }

    @Transactional
    List<MessageView> reply(UUID id, String body, List<MultipartFile> attachments) {
        ActivityNote.about(request(id).getFullName());
        save(id, false, false, body, attachments);
        messages.markAnswered(id);
        return messages(id);
    }

    @Transactional
    List<MessageView> noAnswerNeeded(UUID id) {
        request(id);
        messages.markAnswered(id);
        return messages(id);
    }

    // ------------------------------------------------------------ helpers

    private ServiceMessage save(UUID id, boolean fromClient, boolean problem, String body, List<MultipartFile> attachments) {
        String text = body == null ? "" : body.trim();
        if (text.isEmpty() && attachments.isEmpty()) throw new BadRequestException("Write a message first.");
        if (text.length() > LONGEST) throw new BadRequestException("This text is too long.");
        ServiceMessage message = new ServiceMessage();
        message.setRequestId(id);
        message.setFromClient(fromClient);
        message.setProblem(problem);
        message.setBody(text);
        message.getFiles().addAll(files.store(attachments));
        return messages.saveAndFlush(message);
    }

    private ServiceRequest request(UUID id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("Request not found."));
    }

    private static MessageView view(ServiceMessage m) {
        List<RequestFileView> files = new ArrayList<>();
        for (RequestFile file : m.getFiles()) {
            files.add(new RequestFileView(file.name(), file.size(), "/api/services/requests/" + m.getRequestId() + "/messages/" + m.getId() + "/files/" + files.size()));
        }
        return new MessageView(m.getId(), m.isFromClient(), m.isProblem(), m.getBody(), m.isAnswered(), m.getCreatedAt(), files);
    }

    private static String shorten(String text) {
        if (text.isEmpty()) return "Sent files.";
        return text.length() <= 160 ? text : text.substring(0, 159) + "…";
    }
}
