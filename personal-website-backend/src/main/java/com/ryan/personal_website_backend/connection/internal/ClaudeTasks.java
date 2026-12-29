package com.ryan.personal_website_backend.connection.internal;

import com.ryan.personal_website_backend.activity.ClaudeDid;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.ApiException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.stream.Collectors;

/**
 * Around every task: checks that the key may do it, writes it in the log, and turns an error into words that Claude can
 * pass on. Outside the transaction, so an error has already undone everything. A task that doesn't say it only reads counts as one that changes things.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
class ClaudeTasks {

    private static final Logger log = LoggerFactory.getLogger(ClaudeTasks.class);

    private final ApplicationEventPublisher events;

    /** What Claude reads when a task didn't work. */
    static final class TaskFailed extends RuntimeException {
        TaskFailed(String message) {
            super(message, null, false, false);
        }
    }

    @Around("@annotation(task)")
    Object run(ProceedingJoinPoint call, McpTool task) throws Throwable {
        boolean changes = !task.annotations().readOnlyHint();
        Authentication who = SecurityContextHolder.getContext().getAuthentication();
        if (!has(who, ClaudeSecurity.READS)) throw new TaskFailed("Only Claude's own key can do this.");
        String untouched = changes ? " Nothing was changed." : "";
        boolean worked = false;
        try {
            if (changes && !has(who, ClaudeSecurity.CHANGES)) throw new TaskFailed("This key can only read. Nothing was changed.");
            Object result = call.proceed();
            worked = true;
            return result;
        } catch (ApiException refused) {
            throw new TaskFailed(refused.getMessage() + untouched);
        } catch (ConstraintViolationException wrong) {
            throw new TaskFailed(wrong.getConstraintViolations().stream().map(one -> {
                String path = one.getPropertyPath().toString();
                return path.substring(path.lastIndexOf('.') + 1) + ": " + one.getMessage();
            }).sorted().collect(Collectors.joining("; ")) + "." + untouched);
        } catch (TaskFailed refused) {
            throw refused;
        } catch (Exception unexpected) {
            log.error("Claude's task {} failed", task.name(), unexpected);
            throw new TaskFailed("Something went wrong on the server. Look the item up to see whether anything was changed.");
        } finally {
            events.publishEvent(new ClaudeDid(who.getName(), task.title(), about(), changes, worked));
        }
    }

    private static boolean has(Authentication who, String role) {
        return who != null && who.getAuthorities().stream().anyMatch(one -> role.equals(one.getAuthority()));
    }

    private static String about() {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        return request == null ? null : (String) request.getAttribute(ActivityNote.ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
    }
}
