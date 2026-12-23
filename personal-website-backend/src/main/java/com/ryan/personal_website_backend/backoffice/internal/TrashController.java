package com.ryan.personal_website_backend.backoffice.internal;

import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.TrashBin;
import com.ryan.personal_website_backend.shared.TrashedItem;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

record TrashResponse(int keptForDays, List<TrashedItem> items) {
}

@Service
@RequiredArgsConstructor
@Transactional
class TrashService {

    static final Duration KEPT_FOR = Duration.ofDays(30);

    private final List<TrashBin> bins;

    @Transactional(readOnly = true)
    public List<TrashedItem> items() {
        return bins.stream().flatMap(bin -> bin.items().stream())
                .sorted(Comparator.comparing(TrashedItem::deletedAt).reversed()).toList();
    }

    public void restore(String kind, UUID id) {
        bins.stream().filter(bin -> bin.kind().equals(kind)).findFirst()
                .orElseThrow(() -> new NotFoundException("Unknown kind of item.")).restore(id);
    }

    @Scheduled(cron = "0 15 4 * * *")
    public void emptyOldItems() {
        Instant cutoff = Instant.now().minus(KEPT_FOR);
        bins.forEach(bin -> bin.purge(cutoff));
    }
}

@RestController
@RequestMapping("/admin/trash")
@RequiredArgsConstructor
class TrashController {

    private final TrashService trash;

    @GetMapping
    TrashResponse items() {
        return new TrashResponse((int) TrashService.KEPT_FOR.toDays(), trash.items());
    }

    @PostMapping("/{kind}/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void restore(@PathVariable String kind, @PathVariable UUID id) {
        trash.restore(kind, id);
    }
}
