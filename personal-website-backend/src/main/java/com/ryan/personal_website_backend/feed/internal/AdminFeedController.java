package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.shared.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Admin-only (secured by the {@code /admin/**} rule): manage shorts and moderate comments. */
@RestController
@RequestMapping("/admin/feeds")
@RequiredArgsConstructor
class AdminFeedController {

    private final FeedService feed;

    @GetMapping
    PageResponse<ShortResponse> list(@RequestParam(required = false) String q,
                                     @RequestParam(defaultValue = "0") int page) {
        return feed.adminList(q, page);
    }

    @GetMapping("/{id}")
    ShortResponse get(@PathVariable UUID id) {
        return feed.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ShortResponse create(@Valid @RequestBody ShortRequest request) {
        return feed.create(request);
    }

    @PutMapping("/{id}")
    ShortResponse update(@PathVariable UUID id, @Valid @RequestBody ShortRequest request) {
        return feed.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        feed.delete(id);
    }

    @GetMapping("/{id}/comments")
    PageResponse<AdminCommentResponse> comments(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page) {
        return feed.adminComments(id, page);
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteComment(@PathVariable UUID commentId) {
        feed.deleteComment(commentId);
    }
}
