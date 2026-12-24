package com.ryan.personal_website_backend.freelance.internal;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.ryan.personal_website_backend.shared.JdbcTrashBin;
import com.ryan.personal_website_backend.shared.NotFoundException;
import com.ryan.personal_website_backend.shared.TrashBin;
import com.ryan.personal_website_backend.shared.TrashedItem;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * A ready-made service, for example a store.
 *
 * @param area        the box it stands in: WEBSITE, BUSINESS or CODE
 * @param icon        the name of a drawing of the site
 * @param explainEn   what it is, for someone who never heard of it
 * @param featuresEn  one feature per line
 * @param hosted      a website with a server to choose; otherwise the price comes after a look
 * @param price       a fixed price in pounds without a server, 0 for free; null when it comes after a look
 * @param plan        the server that fits it
 * @param selected    extras that are ticked at the start
 * @param recommended extras with a mark, whatever the server
 * @param free        extras that cost nothing with it
 */
record ServicePackage(UUID id, @NotNull @Pattern(regexp = "WEBSITE|BUSINESS|CODE") String area, @NotBlank @Size(max = 32) String icon,
                      @NotBlank @Size(max = 160) String titleEn, @NotBlank @Size(max = 160) String titleAr, @Size(max = 80) String techName,
                      @NotBlank @Size(max = 500) String textEn, @NotBlank @Size(max = 500) String textAr,
                      @Size(max = 2000) String explainEn, @Size(max = 2000) String explainAr,
                      @Size(max = 4000) String featuresEn, @Size(max = 4000) String featuresAr,
                      boolean hosted, @DecimalMin("0") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal price, String plan, @NotNull List<String> selected, @NotNull List<String> recommended, @NotNull List<String> free,
                      boolean active) {
}

/** Everything the Services page needs. */
record CatalogueView(@JsonUnwrapped Offers offers, List<ServicePackage> packages) {
}

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class Catalogue {

    private final JdbcTemplate jdbc;

    @Bean
    static TrashBin servicePackageTrash(JdbcTemplate jdbc) {
        return new JdbcTrashBin(jdbc, "service-package", "service_packages") {
            @Override
            public List<TrashedItem> items() {
                return query("SELECT id, title_en AS title, deleted_at FROM service_packages WHERE deleted_at IS NOT NULL");
            }
        };
    }

    List<ServicePackage> all() {
        return jdbc.query("SELECT * FROM service_packages WHERE deleted_at IS NULL ORDER BY position, title_en", (row, n) -> new ServicePackage(
                row.getObject("id", UUID.class), row.getString("area"), row.getString("icon"), row.getString("title_en"), row.getString("title_ar"),
                row.getString("tech_name"), row.getString("text_en"), row.getString("text_ar"), row.getString("explain_en"), row.getString("explain_ar"),
                row.getString("features_en"), row.getString("features_ar"), row.getBoolean("hosted"), row.getBigDecimal("price"), row.getString("plan"),
                codes(row.getString("selected")), codes(row.getString("recommended")), codes(row.getString("free")), row.getBoolean("active")));
    }

    List<ServicePackage> active() {
        return all().stream().filter(ServicePackage::active).toList();
    }

    ServicePackage requireActive(UUID id) {
        return active().stream().filter(item -> item.id().equals(id)).findFirst()
                .orElseThrow(() -> new BadRequestException("This service isn't offered any more. Choose another one."));
    }

    /** A new one, without an id, comes last. */
    @Transactional
    List<ServicePackage> save(UUID id, ServicePackage p) {
        UUID key = id == null ? UUID.randomUUID() : id;
        if (id == null) {
            jdbc.update("""
                    INSERT INTO service_packages (id, position, area, icon, title_en, title_ar, text_en, text_ar, hosted)
                    VALUES (?, (SELECT COALESCE(MAX(position), 0) + 1 FROM service_packages), ?, ?, ?, ?, ?, ?, ?)""",
                    key, p.area(), p.icon(), p.titleEn(), p.titleAr(), p.textEn(), p.textAr(), p.hosted());
        }
        int saved = jdbc.update("""
                UPDATE service_packages SET area = ?, icon = ?, title_en = ?, title_ar = ?, tech_name = ?, text_en = ?, text_ar = ?, explain_en = ?, explain_ar = ?,
                    features_en = ?, features_ar = ?, hosted = ?, price = ?, plan = ?, selected = ?, recommended = ?, free = ?, active = ? WHERE id = ? AND deleted_at IS NULL""",
                p.area(), p.icon(), p.titleEn().trim(), p.titleAr().trim(), text(p.techName()), p.textEn().trim(), p.textAr().trim(), text(p.explainEn()), text(p.explainAr()),
                text(p.featuresEn()), text(p.featuresAr()), p.hosted(), p.hosted() ? null : p.price(), p.hosted() ? text(p.plan()) : null, String.join(",", p.selected()),
                String.join(",", p.recommended()), String.join(",", p.free()), p.active(), key);
        if (saved == 0) throw new NotFoundException("Service not found.");
        ActivityNote.about(p.titleEn().trim());
        return all();
    }

    @Transactional
    List<ServicePackage> order(List<UUID> ids) {
        for (int i = 0; i < ids.size(); i++) jdbc.update("UPDATE service_packages SET position = ? WHERE id = ?", i + 1, ids.get(i));
        return all();
    }

    @Transactional
    void delete(UUID id) {
        all().stream().filter(item -> item.id().equals(id)).findFirst().ifPresent(item -> ActivityNote.about(item.titleEn()));
        if (jdbc.update("UPDATE service_packages SET deleted_at = now() WHERE id = ? AND deleted_at IS NULL", id) == 0) throw new NotFoundException("Service not found.");
    }

    static List<String> codes(String list) {
        return list == null || list.isBlank() ? List.of() : Arrays.asList(list.split(","));
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
