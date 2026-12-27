package com.ryan.personal_website_backend.course.internal;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Runs the waiting answers one after the other, on a thread of its own so nothing else on the site waits for them.
 * What waits is in the database, so a restart loses nothing.
 */
@Component
@RequiredArgsConstructor
class SubmissionChecker {

    private static final Logger log = LoggerFactory.getLogger(SubmissionChecker.class);
    private static final Duration GIVE_UP_AFTER = Duration.ofMinutes(10);

    private final AssignmentSubmissionRepo submissions;
    private final CodeRunner runner;
    private final TransactionTemplate transaction;
    private final JsonMapper json;
    private final ScheduledExecutorService thread = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().name("code-checks").daemon().factory());

    /** An answer is waiting to be run. */
    record CheckAsked() {
    }

    private record Job(UUID id, Instant askedAt, String language, String solution, String code, List<AssignmentCheck> cases) {
    }

    @EventListener(ApplicationReadyEvent.class)
    void start() {
        // For what a restart left behind, and for a runner that was down.
        thread.scheduleWithFixedDelay(this::checkWaiting, 1, 15, TimeUnit.SECONDS);
    }

    @TransactionalEventListener
    void onAsked(CheckAsked event) {
        thread.execute(this::checkWaiting);
    }

    @PreDestroy
    void stop() {
        thread.shutdownNow();
    }

    private void checkWaiting() {
        try {
            for (UUID id : submissions.waitingForCheck()) {
                Job job = transaction.execute(status -> submissions.findById(id).map(SubmissionChecker::job).orElse(null));
                if (job != null) check(job);
            }
        } catch (RuntimeException e) {
            log.warn("Checking the submitted code failed; it is tried again.", e); // an exception would end the schedule
        }
    }

    private void check(Job job) {
        try {
            JsonNode found = runner.check(job.language(), job.solution(), job.code(), job.cases());
            save(job, AssignmentSubmission.Check.valueOf(found.path("result").asString()), found.toString());
        } catch (IOException e) {
            boolean later = runner.isSetUp() && job.askedAt().plus(GIVE_UP_AFTER).isAfter(Instant.now());
            if (!later) unchecked(job, runner.isSetUp() ? "The code runner didn't answer for 10 minutes." : "No code runner is set up on this server.");
        } catch (IllegalArgumentException e) {
            unchecked(job, "The code runner gave an unknown answer.");
        }
    }

    private void unchecked(Job job, String reason) {
        save(job, AssignmentSubmission.Check.UNCHECKED, json.writeValueAsString(Map.of("reason", reason, "cases", List.of())));
    }

    private void save(Job job, AssignmentSubmission.Check result, String details) {
        transaction.executeWithoutResult(status -> submissions.saveCheck(job.id(), job.askedAt(), result, details));
    }

    private static Job job(AssignmentSubmission s) {
        Assignment a = s.getAssignment();
        return new Job(s.getId(), s.getCheckAskedAt(), a.getLanguage(), a.getSolution(), s.getCode(), List.copyOf(a.getChecks()));
    }
}
