package com.ryan.personal_website_backend.backoffice.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.Translations;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @param to          the language it is missing in: "ar" for an English text, "en" for an Arabic one
 * @param translation null while it is missing
 */
record ContentText(String kind, String text, String to, String translation) {
}

record TranslationRequest(@NotBlank @Size(max = 200_000) String text, @Size(max = 200_000) String translation) {
}

/** Everything visitors read that isn't part of the page itself, and its translation. */
@RestController
@RequiredArgsConstructor
class TranslationController {

    /** What visitors read, from every part of the site, in the order it is worth translating. */
    private static final String TEXTS = """
            SELECT kind, text FROM (
            SELECT 1 AS place, 'Course' AS kind, title AS text, title AS sort, 1 AS part FROM courses WHERE deleted_at IS NULL
            UNION ALL SELECT 1, 'Course', description, title, 2 FROM courses WHERE deleted_at IS NULL
            UNION ALL SELECT 2, 'Article', title, title, 1 FROM articles WHERE deleted_at IS NULL
            UNION ALL SELECT 2, 'Article', content, title, 2 FROM articles WHERE deleted_at IS NULL
            UNION ALL SELECT 3, 'Event', title, title, 1 FROM events WHERE deleted_at IS NULL
            UNION ALL SELECT 3, 'Event', description, title, 2 FROM events WHERE deleted_at IS NULL
            UNION ALL SELECT 4, 'Announcement', title, title, 1 FROM pins WHERE title IS NOT NULL
            UNION ALL SELECT 5, 'Short', title, title, 1 FROM shorts WHERE deleted_at IS NULL
            UNION ALL SELECT 6, 'Section', title, title, 1 FROM sections WHERE deleted_at IS NULL
            UNION ALL SELECT 6, 'Section', description, title, 2 FROM sections WHERE deleted_at IS NULL
            UNION ALL SELECT 7, 'Unit', title, title, 1 FROM units WHERE deleted_at IS NULL
            UNION ALL SELECT 7, 'Unit', description, title, 2 FROM units WHERE deleted_at IS NULL
            UNION ALL SELECT 8, 'Lesson', title, title, 1 FROM lessons WHERE deleted_at IS NULL
            UNION ALL SELECT 9, 'Assignment', title, title, 1 FROM assignments
            UNION ALL SELECT 9, 'Assignment', instructions, title, 2 FROM assignments
            UNION ALL SELECT 9, 'Assignment', solution_explanation, title, 3 FROM assignments
            UNION ALL SELECT 9, 'Assignment', e.explanation, a.title, 4 FROM assignment_examples e JOIN assignments a ON a.id = e.assignment_id
            UNION ALL SELECT 9, 'Final project', title, title, 5 FROM course_projects
            UNION ALL SELECT 9, 'Final project', instructions, title, 6 FROM course_projects
            UNION ALL SELECT 1, 'Path', title, title, 3 FROM paths WHERE deleted_at IS NULL
            UNION ALL SELECT 1, 'Path', description, title, 4 FROM paths WHERE deleted_at IS NULL
            UNION ALL SELECT 10, 'Resource', title, title, 1 FROM lesson_resources
            UNION ALL SELECT 11, 'Project', title, title, 1 FROM projects
            UNION ALL SELECT 11, 'Project', description, title, 2 FROM projects
            UNION ALL SELECT 11, 'Project', role, title, 3 FROM projects
            UNION ALL SELECT 11, 'Project', purpose, title, 4 FROM projects
            UNION ALL SELECT 11, 'Project', unnest(highlights), title, 5 FROM projects
            UNION ALL SELECT 11, 'Project', unnest(features), title, 6 FROM projects
            UNION ALL SELECT 11, 'Project', how_built, title, 7 FROM projects
            UNION ALL SELECT 11, 'Project', challenge, title, 8 FROM projects
            UNION ALL SELECT 11, 'Project', learned, title, 9 FROM projects
            UNION ALL SELECT 12, 'Experience', role, company, 1 FROM work_experiences
            UNION ALL SELECT 12, 'Experience', summary, company, 2 FROM work_experiences
            UNION ALL SELECT 12, 'Experience', unnest(highlights), company, 3 FROM work_experiences
            UNION ALL SELECT 13, 'Profile', display_name, '', 1 FROM users u JOIN user_authorities a ON a.user_id = u.id WHERE a.authority = 'ROLE_ADMIN'
            UNION ALL SELECT 13, 'Profile', headline, '', 2 FROM users
            UNION ALL SELECT 13, 'Profile', biography, '', 3 FROM users
        ) texts ORDER BY place, sort, part""";

    private final JdbcTemplate jdbc;
    private final Translations translations;

    @GetMapping("/admin/translations")
    List<ContentText> all() {
        Map<String, ContentText> found = new LinkedHashMap<>(); // the same title twice needs one translation
        jdbc.query(TEXTS, row -> {
            String text = row.getString("text");
            if (text == null || text.isBlank()) return;
            String to = other(text);
            found.putIfAbsent(text, new ContentText(row.getString("kind"), text, to, translations.of(to).get(text)));
        });
        return List.copyOf(found.values());
    }

    @PutMapping("/admin/translations")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(@Valid @RequestBody TranslationRequest request) {
        translations.save(other(request.text()), request.text(), request.translation());
        ActivityNote.about(request.text().length() > 80 ? request.text().substring(0, 79) + "…" : request.text());
    }

    /** A text with Arabic letters is written in Arabic, even with a few English terms in it. */
    static String other(String text) {
        return text.codePoints().anyMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.ARABIC) ? "en" : "ar";
    }
}
