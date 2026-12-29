package com.ryan.personal_website_backend.notification.internal;

import com.ryan.personal_website_backend.activity.SuspiciousActivity;
import com.ryan.personal_website_backend.course.AssignmentSubmitted;
import com.ryan.personal_website_backend.course.ProjectSubmitted;
import com.ryan.personal_website_backend.freelance.ServiceRequested;
import com.ryan.personal_website_backend.freelance.ServiceUpdate;
import com.ryan.personal_website_backend.payment.PaymentSubmitted;
import com.ryan.personal_website_backend.shared.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final long STREAM_TIMEOUT_MS = 30 * 60 * 1000L;

    private final AdminNotificationRepo repo;
    private final ApplicationEventPublisher alerts;
    private final List<SseEmitter> streams = new CopyOnWriteArrayList<>();

    // ------------------------------------------------------------ event listeners

    @ApplicationModuleListener
    void on(PaymentSubmitted event) {
        String amount = event.amount().setScale(0, RoundingMode.HALF_UP).toPlainString() + " " + event.currency();
        String method = switch (event.method()) {
            case INSTAPAY -> "InstaPay";
            case VODAFONE_CASH -> "Vodafone Cash";
        };
        create("PAYMENT_SUBMITTED",
                "New payment to review: " + amount,
                event.studentName() + " paid for \"" + event.courseTitle() + "\" with " + method + ".",
                "/admin/payments/" + event.paymentId());
    }

    @ApplicationModuleListener
    void on(AssignmentSubmitted event) {
        create("ASSIGNMENT_SUBMITTED",
                "New assignment to review: " + event.assignmentTitle(),
                event.studentName() + " submitted an answer in \"" + event.courseTitle() + "\".",
                "/admin/submissions/" + event.submissionId());
    }

    @ApplicationModuleListener
    void on(ProjectSubmitted event) {
        create("PROJECT_SUBMITTED", "New project to review: " + event.projectTitle(),
                event.studentName() + " wants to beat the boss of \"" + event.courseTitle() + "\".",
                "/admin/projects-to-review/" + event.submissionId());
    }

    @ApplicationModuleListener
    void on(ServiceRequested event) {
        create("SERVICE_REQUESTED", "New client: " + event.clientName(), "They want " + event.what() + ".",
                "/admin/requests/" + event.requestId());
    }

    @ApplicationModuleListener
    void on(ServiceUpdate event) {
        create("SERVICE_UPDATE", event.title(), event.text(), "/admin/requests/" + event.requestId());
    }

    @ApplicationModuleListener
    void on(SuspiciousActivity event) {
        create("SECURITY", event.title(), event.text(), event.link());
    }

    // ------------------------------------------------------------ queries & commands

    List<NotificationResponse> latest(int limit) {
        return repo.findAllByOrderByCreatedAtDesc(PageRequest.of(0, Math.min(Math.max(limit, 1), 100))).stream()
                .map(NotificationService::response).toList();
    }

    long unreadCount() {
        return repo.countByReadAtIsNull();
    }

    @Transactional
    void markRead(UUID id) {
        AdminNotification notification = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Notification not found."));
        if (notification.getReadAt() == null) notification.setReadAt(Instant.now());
        broadcast("unread", Map.of("unread", repo.countByReadAtIsNull()));
    }

    @Transactional
    void markAllRead() {
        repo.markAllRead(Instant.now());
        broadcast("unread", Map.of("unread", 0));
    }

    @Transactional
    void create(String type, String title, String body, String link) {
        AdminNotification notification = repo.save(new AdminNotification(type, title.length() <= 255 ? title : title.substring(0, 254) + "…", body, link));
        broadcast("notification", response(notification));
        alerts.publishEvent(new AdminAlert(title, body, link));
    }

    // ------------------------------------------------------------ live stream

    SseEmitter openStream() {
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        streams.add(emitter);
        emitter.onCompletion(() -> streams.remove(emitter));
        emitter.onTimeout(() -> streams.remove(emitter));
        emitter.onError(error -> streams.remove(emitter));
        send(emitter, "unread", Map.of("unread", unreadCount()));
        return emitter;
    }

    /** Keeps idle connections open through proxies that close silent streams. */
    @Scheduled(fixedDelay = 25_000)
    void heartbeat() {
        streams.forEach(emitter -> send(emitter, "ping", Map.of()));
    }

    private void broadcast(String name, Object data) {
        streams.forEach(emitter -> send(emitter, name, data));
    }

    private void send(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
        } catch (IOException | IllegalStateException closed) {
            log.debug("Dropping closed notification stream");
            streams.remove(emitter);
        }
    }

    private static NotificationResponse response(AdminNotification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getLink(),
                n.getReadAt() != null, n.getCreatedAt());
    }
}
