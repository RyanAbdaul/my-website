package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "saved_replies")
@Getter
@NoArgsConstructor
class SavedReply {

    @Id
    private UUID id = UUID.randomUUID();
    @Column(nullable = false, length = 80)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    SavedReply(String title, String body) {
        this.title = title;
        this.body = body;
    }
}

interface SavedReplyRepo extends JpaRepository<SavedReply, UUID> {

    List<SavedReply> findAllByOrderByTitleAsc();

    boolean existsByTitleIgnoreCase(String title);
}

record SavedReplyView(UUID id, String title, String body) {
}

record SavedReplyRequest(@NotBlank @Size(max = 80) String title, @NotBlank @Size(max = 20_000) String body) {
}

/** Feedback for common mistakes, one tap away while reviewing. */
@RestController
@RequestMapping("/admin/saved-replies")
@RequiredArgsConstructor
class SavedReplyController {

    private final SavedReplyRepo replies;

    @GetMapping
    List<SavedReplyView> all() {
        return replies.findAllByOrderByTitleAsc().stream().map(r -> new SavedReplyView(r.getId(), r.getTitle(), r.getBody())).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<SavedReplyView> add(@Valid @RequestBody SavedReplyRequest request) {
        String title = request.title().trim();
        if (replies.existsByTitleIgnoreCase(title)) throw new ConflictException("You already have a saved reply with this name.");
        replies.save(new SavedReply(title, request.body().trim()));
        return all();
    }

    @DeleteMapping("/{id}")
    List<SavedReplyView> delete(@PathVariable UUID id) {
        replies.deleteById(id);
        return all();
    }
}
