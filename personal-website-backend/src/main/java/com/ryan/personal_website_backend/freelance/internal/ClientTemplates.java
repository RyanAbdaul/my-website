package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

record ClientTemplate(UUID id, @NotBlank @Size(max = 32) String box, @NotBlank @Size(max = 80) String name, @NotBlank @Size(max = 5000) String text, Integer uses) {
}

/** Texts the admin pastes into the boxes of a client's project. The most used come first; between equals, the box says where one was written, to show it there first. */
@RestController
@RequestMapping("/admin/client-templates")
@RequiredArgsConstructor
class ClientTemplates {

    private final JdbcTemplate jdbc;

    @GetMapping
    List<ClientTemplate> all() {
        return jdbc.query("SELECT id, box, name, body, uses FROM client_templates ORDER BY uses DESC, LOWER(name), created_at", (row, n) ->
                new ClientTemplate(row.getObject("id", UUID.class), row.getString("box"), row.getString("name"), row.getString("body"), row.getInt("uses")));
    }

    @PostMapping
    List<ClientTemplate> add(@Valid @RequestBody ClientTemplate template) {
        jdbc.update("INSERT INTO client_templates (id, box, name, body) VALUES (?, ?, ?, ?)", UUID.randomUUID(), template.box(), template.name().trim(), template.text().trim());
        ActivityNote.about(template.name().trim());
        return all();
    }

    @PutMapping("/{id}")
    List<ClientTemplate> edit(@PathVariable UUID id, @Valid @RequestBody ClientTemplate template) {
        if (jdbc.update("UPDATE client_templates SET name = ?, body = ? WHERE id = ?", template.name().trim(), template.text().trim(), id) == 0) throw new NotFoundException("Template not found.");
        ActivityNote.about(template.name().trim());
        return all();
    }

    /** Counts that one was pasted. */
    @PostMapping("/{id}/use")
    List<ClientTemplate> use(@PathVariable UUID id) {
        jdbc.update("UPDATE client_templates SET uses = uses + 1 WHERE id = ?", id);
        return all();
    }

    @DeleteMapping("/{id}")
    List<ClientTemplate> delete(@PathVariable UUID id) {
        jdbc.update("DELETE FROM client_templates WHERE id = ?", id);
        return all();
    }
}
