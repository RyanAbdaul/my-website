package com.ryan.personal_website_backend.site.internal;

import com.ryan.personal_website_backend.shared.Localized;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.PinSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "pins")
@Getter
@Setter
@NoArgsConstructor
class Pin {

    static final String ANNOUNCEMENT = "ANNOUNCEMENT";

    @Id
    private UUID id = UUID.randomUUID();
    @Column(nullable = false, length = 32)
    private String kind;
    @Column(name = "target_id")
    private UUID targetId;
    /** Only announcements have their own text and link; the rest take them from the item. */
    @Column(length = 200)
    private String title;
    @Column(length = 500)
    private String link;
    @Column(name = "on_home", nullable = false)
    private boolean onHome;
    private Instant until;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}

interface PinRepo extends JpaRepository<Pin, UUID> {

    List<Pin> findAllByOrderByCreatedAtDesc();

    Optional<Pin> findByKindAndTargetId(String kind, UUID targetId);
}

/** {@code visible} is false once the pin has ended, or while its item is a draft or in the trash. */
record PinView(UUID id, String kind, UUID targetId, @Localized String title, String link, boolean onHome, Instant until, boolean visible) {
}

/** Without {@code targetId} it is an announcement; its link may be a page of this site or a full web address. */
record PinRequest(@NotBlank String kind, UUID targetId, @Size(max = 200) String title,
                  @Size(max = 500) @Pattern(regexp = "^$|^/(?!/)\\S*$|^https?://\\S+$", message = "must start with / or https://") String link,
                  Boolean onHome, Instant until) {
}

@RestController
@RequiredArgsConstructor
@Transactional
class PinController {

    private final PinRepo pins;
    private final List<PinSource> sources;

    /** Newest pin first. */
    @GetMapping("/site/pins")
    @Transactional(readOnly = true)
    public List<PinView> visible() {
        return views().stream().filter(PinView::visible).toList();
    }

    @GetMapping("/admin/pins")
    @Transactional(readOnly = true)
    public List<PinView> all() {
        return views();
    }

    /** Pins an item, or changes the pin it already has. */
    @PutMapping("/admin/pins")
    public List<PinView> pin(@Valid @RequestBody PinRequest request) {
        boolean announcement = Pin.ANNOUNCEMENT.equals(request.kind());
        if (request.until() != null && request.until().isBefore(Instant.now())) throw new BadRequestException("The end date is in the past.");
        if (announcement && (request.title() == null || request.title().isBlank())) throw new BadRequestException("Write the announcement first.");
        if (!announcement && (request.targetId() == null || !source(request.kind()).findPublic(List.of(request.targetId())).containsKey(request.targetId()))) {
            throw new BadRequestException("Publish it before you pin it.");
        }
        Pin pin = announcement ? new Pin() : pins.findByKindAndTargetId(request.kind(), request.targetId()).orElseGet(Pin::new);
        pin.setKind(request.kind());
        if (announcement) {
            pin.setTitle(request.title().trim());
            pin.setLink(request.link() == null || request.link().isBlank() ? null : request.link());
        } else {
            pin.setTargetId(request.targetId());
        }
        pin.setOnHome(announcement || Boolean.TRUE.equals(request.onHome()));
        pin.setUntil(request.until());
        pins.saveAndFlush(pin);
        List<PinView> updated = views();
        updated.stream().filter(view -> view.id().equals(pin.getId())).findFirst().ifPresent(view -> ActivityNote.about(view.title()));
        return updated;
    }

    @DeleteMapping("/admin/pins/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unpin(@PathVariable UUID id) {
        pins.deleteById(id);
    }

    private PinSource source(String kind) {
        return sources.stream().filter(source -> source.pinKind().equals(kind)).findFirst()
                .orElseThrow(() -> new NotFoundException("This can't be pinned."));
    }

    private List<PinView> views() {
        List<Pin> all = pins.findAllByOrderByCreatedAtDesc();
        Map<String, Map<UUID, PinSource.Target>> targets = sources.stream().collect(Collectors.toMap(PinSource::pinKind,
                source -> source.findPublic(all.stream().filter(pin -> pin.getKind().equals(source.pinKind()))
                        .map(Pin::getTargetId).filter(Objects::nonNull).toList())));
        Instant now = Instant.now();
        return all.stream().map(pin -> {
            boolean running = pin.getUntil() == null || pin.getUntil().isAfter(now);
            if (Pin.ANNOUNCEMENT.equals(pin.getKind())) {
                return new PinView(pin.getId(), pin.getKind(), null, pin.getTitle(), pin.getLink(), true, pin.getUntil(), running);
            }
            PinSource.Target target = targets.getOrDefault(pin.getKind(), Map.of()).get(pin.getTargetId());
            return new PinView(pin.getId(), pin.getKind(), pin.getTargetId(), target == null ? "Draft or deleted item" : target.title(),
                    target == null ? null : target.link(), pin.isOnHome(), pin.getUntil(), running && target != null);
        }).toList();
    }
}
