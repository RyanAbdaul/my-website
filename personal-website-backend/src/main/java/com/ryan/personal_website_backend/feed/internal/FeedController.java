package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Public feed (anyone can watch and read comments); commenting needs a signed-in student. */
@RestController
@RequiredArgsConstructor
class FeedController {

    private final FeedService feed;

    @GetMapping("/feeds")
    @RateLimit(RateLimitTier.RELAXED)
    PageResponse<ShortResponse> list(@RequestParam(name = "tag", required = false) List<String> tags,
                                     @RequestParam(defaultValue = "0") int page) {
        return feed.feed(tags, page);
    }

    @GetMapping("/feeds/tags")
    List<TagResponse> tags() {
        return feed.tags();
    }

    @GetMapping("/feeds/{id}")
    ShortResponse get(@PathVariable UUID id) {
        return feed.getPublic(id);
    }

    @GetMapping("/feeds/{id}/comments")
    PageResponse<CommentResponse> comments(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page) {
        return feed.comments(id, page);
    }

    @PostMapping("/feeds/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    CommentResponse comment(@PathVariable UUID id, @Valid @RequestBody CommentRequest request,
                            Authentication authentication) {
        return feed.addComment(id, authentication.getName(), request);
    }
}
