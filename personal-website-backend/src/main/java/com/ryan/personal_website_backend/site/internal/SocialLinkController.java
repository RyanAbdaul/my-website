package com.ryan.personal_website_backend.site.internal;

import com.ryan.personal_website_backend.shared.WebLink;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.IntStream;

/** A page of the owner on another site, such as TikTok. Its place in the list is its key. */
@Entity
@Table(name = "social_links")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class SocialLink {

    @Id
    private Integer position;
    @Column(nullable = false, length = 40)
    private String name;
    @Column(nullable = false, length = 500)
    private String url;
    @Column(nullable = false, length = 500)
    private String icon;
    @Column(nullable = false, length = 7)
    private String color;
    @Column(nullable = false)
    private boolean visible;
}

interface SocialLinkRepo extends JpaRepository<SocialLink, Integer> {

    List<SocialLink> findAllByOrderByPosition();
}

/** {@code icon} is a drawn icon ("pixel:tiktok") or an uploaded picture; {@code color} is what stands behind it. */
record SocialLinkDto(
        @NotBlank @Size(max = 40) String name,
        @NotBlank @Size(max = 500) @Pattern(regexp = WebLink.PATTERN, message = WebLink.MESSAGE) String url,
        @NotBlank @Size(max = 500) @Pattern(regexp = "^pixel:[a-z0-9-]{1,30}$|^(/api/uploads/|https?://)\\S+$", message = "must be a drawn icon or an uploaded picture") String icon,
        @NotNull @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "must look like #8328e6") String color,
        boolean visible) {

    static SocialLinkDto of(SocialLink link) {
        return new SocialLinkDto(link.getName(), link.getUrl(), link.getIcon(), link.getColor(), link.isVisible());
    }
}

record SocialLinksRequest(@NotNull @Size(max = 20, message = "can hold up to 20 links") List<@NotNull @Valid SocialLinkDto> links) {
}

@RestController
@RequiredArgsConstructor
@Transactional
class SocialLinkController {

    private final SocialLinkRepo repo;

    @GetMapping("/site/social")
    @Transactional(readOnly = true)
    public List<SocialLinkDto> visible() {
        return all().stream().filter(SocialLinkDto::visible).toList();
    }

    /** Also the hidden ones. */
    @GetMapping("/admin/site/social")
    @Transactional(readOnly = true)
    public List<SocialLinkDto> all() {
        return repo.findAllByOrderByPosition().stream().map(SocialLinkDto::of).toList();
    }

    /** Saves the whole list in the order it arrives; links that are missing from it are removed. */
    @PutMapping("/admin/site/social")
    public List<SocialLinkDto> replace(@Valid @RequestBody SocialLinksRequest request) {
        List<SocialLinkDto> links = request.links();
        repo.deleteAllInBatch();
        repo.saveAllAndFlush(IntStream.range(0, links.size()).mapToObj(position -> {
            SocialLinkDto link = links.get(position);
            return new SocialLink(position, link.name().trim(), link.url().trim(), link.icon(), link.color().toLowerCase(), link.visible());
        }).toList());
        return all();
    }
}
