package com.ryan.personal_website_backend.backoffice.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.LinkedHashSet;
import java.util.List;

/** @param pinned the last part of each tab's address, for example "payments", in the order they stand in */
record Menu(@NotNull @Size(max = 40) List<@NotNull @Pattern(regexp = "[a-z-]{1,40}") String> pinned) {
}

/** The tabs an admin pinned. Kept here and not in the browser, so the phone and the computer show the same ones. */
@RestController
@RequestMapping("/admin/menu")
@RequiredArgsConstructor
class MenuController {

    private final JdbcTemplate jdbc;

    @GetMapping
    Menu menu(Principal who) {
        return new Menu(jdbc.queryForList("""
                SELECT p.item FROM admin_menu_pins p JOIN users u ON u.id = p.user_id
                WHERE u.email = ? ORDER BY p.position""", String.class, who.getName()));
    }

    @PutMapping
    @Transactional
    Menu save(Principal who, @Valid @RequestBody Menu menu) {
        jdbc.update("DELETE FROM admin_menu_pins WHERE user_id = (SELECT id FROM users WHERE email = ?)", who.getName());
        int position = 0;
        for (String item : new LinkedHashSet<>(menu.pinned())) {
            jdbc.update("INSERT INTO admin_menu_pins (user_id, item, position) SELECT id, ?, ? FROM users WHERE email = ?", item, position++, who.getName());
        }
        return menu(who);
    }
}
