package com.ryan.personal_website_backend.shared;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/**
 * Translations of the site's own content: course titles, articles, events. The key is the original text, so nothing else has
 * to know about languages, and a text that is edited later counts as untranslated until someone looks at it again.
 */
@Component
public class Translations {

    /** Serializers are made by Jackson, not by Spring, so they reach the only instance this way. */
    private static volatile Translations instance;

    private final JdbcTemplate jdbc;
    /** language, then original text, then translation. Small enough to keep: titles, descriptions and a few articles. */
    private volatile Map<String, Map<String, String>> texts;

    Translations(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        instance = this;
    }

    /** The text in the language the visitor's page asks for, or as it is. */
    static String forVisitor(String text) {
        Translations translations = instance;
        String language = language();
        return translations == null || language == null || text == null ? text : translations.of(language).getOrDefault(text, text);
    }

    public Map<String, String> of(String language) {
        Map<String, Map<String, String>> known = texts;
        if (known == null) texts = known = load();
        return known.getOrDefault(language, Map.of());
    }

    /** An empty translation removes it. */
    public void save(String language, String source, String text) {
        if (text == null || text.isBlank()) {
            jdbc.update("DELETE FROM content_translations WHERE hash = ? AND language = ?", hash(source), language);
        } else {
            jdbc.update("""
                    INSERT INTO content_translations (hash, language, source, text) VALUES (?, ?, ?, ?)
                    ON CONFLICT (hash, language) DO UPDATE SET text = EXCLUDED.text, updated_at = now()""", hash(source), language, source, text.trim());
        }
        texts = null;
    }

    private Map<String, Map<String, String>> load() {
        Map<String, Map<String, String>> found = new HashMap<>();
        jdbc.query("SELECT language, source, text FROM content_translations", row -> {
            found.computeIfAbsent(row.getString(1), language -> new HashMap<>()).put(row.getString(2), row.getString(3));
        });
        return found;
    }

    /** The page says which language it shows. The admin panel asks for none, so it never saves a translation over an original. */
    private static String language() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) return null;
        HttpServletRequest request = attributes.getRequest();
        String asked = request.getHeader("Accept-Language");
        if (asked == null || request.getServletPath().startsWith("/admin")) return null;
        return asked.equals("ar") || asked.equals("en") ? asked : null;
    }

    static String hash(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
