package com.ryan.personal_website_backend.feed.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Extracts the 11-character video id from a YouTube link; anything that is not YouTube is rejected. */
final class YouTubeLinks {

    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final Set<String> YOUTUBE_HOSTS = Set.of("youtube.com", "www.youtube.com", "m.youtube.com");
    private static final String INVALID = "Paste a YouTube Shorts link, e.g. https://youtube.com/shorts/VIDEO_ID or https://youtu.be/VIDEO_ID.";

    private YouTubeLinks() {
    }

    static String videoId(String link) {
        if (link == null || link.isBlank()) throw new BadRequestException(INVALID);
        String trimmed = link.trim();
        if (!trimmed.contains("://")) trimmed = "https://" + trimmed;
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new BadRequestException(INVALID);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (!scheme.equals("https") && !scheme.equals("http")) throw new BadRequestException(INVALID);

        String candidate = null;
        if (host.equals("youtu.be")) {
            candidate = firstSegment(path);
        } else if (YOUTUBE_HOSTS.contains(host)) {
            String[] parts = path.split("/");
            if (parts.length >= 3 && (parts[1].equals("shorts") || parts[1].equals("embed") || parts[1].equals("live"))) {
                candidate = parts[2];
            } else if (path.equals("/watch")) {
                candidate = queryParam(uri.getRawQuery(), "v");
            }
        }
        if (candidate == null || !VIDEO_ID.matcher(candidate).matches()) throw new BadRequestException(INVALID);
        return candidate;
    }

    private static String firstSegment(String path) {
        String[] parts = path.split("/");
        return parts.length >= 2 ? parts[1] : null;
    }

    private static String queryParam(String query, String name) {
        if (query == null) return null;
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) return pair.substring(eq + 1);
        }
        return null;
    }
}
