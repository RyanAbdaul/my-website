package com.ryan.personal_website_backend.notification.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The bell in the header. The student is always taken from the token. */
@RestController
@RequestMapping("/news/me")
@RequiredArgsConstructor
class StudentNewsController {

    private final StudentNews news;
    private final StudentDirectory students;

    /** Every page asks for this, so an account without a student profile gets an empty list instead of an error. */
    @GetMapping
    NewsResponse latest(Authentication who) {
        return students.findByEmail(who.getName()).map(StudentRef::id).map(news::latest).orElseGet(() -> new NewsResponse(0, List.of()));
    }

    @PostMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(Authentication who) {
        students.findByEmail(who.getName()).map(StudentRef::id).ifPresent(news::markRead);
    }
}
