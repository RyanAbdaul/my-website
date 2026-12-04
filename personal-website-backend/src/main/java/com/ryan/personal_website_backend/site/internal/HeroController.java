package com.ryan.personal_website_backend.site.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

interface HeroSettingsRepo extends JpaRepository<HeroSettings, Integer> {
}

/** One picture layer in the hero. */
record HeroLayer(
        @Size(max = 1000) @Pattern(regexp = "^$|^(/api/uploads/|https?://).+", message = "must be an uploaded image") String imageUrl,
        @NotNull @DecimalMin("-50") @DecimalMax("150") Double x,
        @NotNull @DecimalMin("-50") @DecimalMax("150") Double y,
        @NotNull @DecimalMin("5") @DecimalMax("200") Double width,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double rotation
) {
}

record HeroResponse(HeroLayer character, HeroLayer sword, boolean swordVisible, boolean swordFloat, Instant updatedAt) {
}

record HeroRequest(@NotNull @Valid HeroLayer character, @NotNull @Valid HeroLayer sword,
                   boolean swordVisible, boolean swordFloat) {
}

@RestController
@RequiredArgsConstructor
class HeroController {

    private final HeroSettingsRepo repo;

    @GetMapping("/site/hero")
    @Transactional(readOnly = true)
    HeroResponse get() {
        return response(settings());
    }

    @PutMapping("/admin/site/hero")
    @Transactional
    HeroResponse update(@Valid @RequestBody HeroRequest request) {
        HeroSettings hero = settings();
        HeroLayer character = request.character();
        hero.setCharacterImageUrl(blankToNull(character.imageUrl()));
        hero.setCharacterX(character.x());
        hero.setCharacterY(character.y());
        hero.setCharacterWidth(character.width());
        hero.setCharacterRotation(character.rotation());
        HeroLayer sword = request.sword();
        hero.setSwordImageUrl(blankToNull(sword.imageUrl()));
        hero.setSwordX(sword.x());
        hero.setSwordY(sword.y());
        hero.setSwordWidth(sword.width());
        hero.setSwordRotation(sword.rotation());
        hero.setSwordVisible(request.swordVisible());
        hero.setSwordFloat(request.swordFloat());
        hero.setUpdatedAt(Instant.now());
        return response(repo.save(hero));
    }

    private HeroSettings settings() {
        return repo.findById(HeroSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("site_hero row is missing"));
    }

    private static HeroResponse response(HeroSettings h) {
        return new HeroResponse(
                new HeroLayer(h.getCharacterImageUrl(), h.getCharacterX(), h.getCharacterY(), h.getCharacterWidth(), h.getCharacterRotation()),
                new HeroLayer(h.getSwordImageUrl(), h.getSwordX(), h.getSwordY(), h.getSwordWidth(), h.getSwordRotation()),
                h.isSwordVisible(), h.isSwordFloat(), h.getUpdatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
