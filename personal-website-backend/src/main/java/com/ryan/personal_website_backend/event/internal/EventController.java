package com.ryan.personal_website_backend.event.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import com.ryan.personal_website_backend.shared.SiteMailer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class EventController {

    private final EventService events;
    private final StudentDirectory students;
    private final SiteMailer mailer;

    @GetMapping("/events")
    List<EventView> list(Authentication who) {
        return events.list(studentId(who), false);
    }

    @GetMapping("/events/{id}")
    EventView get(@PathVariable UUID id, Authentication who) {
        return events.get(id, studentId(who), false);
    }

    @PostMapping("/events/{id}/signup")
    @RateLimit(RateLimitTier.STRICT)
    EventView signUp(@PathVariable UUID id, Authentication who) {
        return events.signUp(id, students.requireByEmail(who.getName()).id());
    }

    @DeleteMapping("/events/{id}/signup")
    EventView leave(@PathVariable UUID id, Authentication who) {
        return events.leave(id, students.requireByEmail(who.getName()).id());
    }

    // ------------------------------------------------------------ admin

    @GetMapping("/admin/events")
    List<EventView> all() {
        return events.list(null, true);
    }

    @GetMapping("/admin/events/{id}")
    AdminEventDetail detail(@PathVariable UUID id) {
        return new AdminEventDetail(events.get(id, null, true), events.guests(id), mailer.configured());
    }

    @PostMapping("/admin/events")
    @ResponseStatus(HttpStatus.CREATED)
    AdminEventDetail create(@Valid @RequestBody EventRequest request) {
        return detail(events.save(null, request));
    }

    @PutMapping("/admin/events/{id}")
    AdminEventDetail update(@PathVariable UUID id, @Valid @RequestBody EventRequest request) {
        return detail(events.save(id, request));
    }

    @DeleteMapping("/admin/events/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        events.delete(id);
    }

    private UUID studentId(Authentication who) {
        return who == null || who instanceof AnonymousAuthenticationToken ? null : students.findByEmail(who.getName()).map(StudentRef::id).orElse(null);
    }
}
