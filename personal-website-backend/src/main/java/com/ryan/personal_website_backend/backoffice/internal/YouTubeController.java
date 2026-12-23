package com.ryan.personal_website_backend.backoffice.internal;

import com.ryan.personal_website_backend.shared.YouTubeLinks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** {@code title} is null when YouTube didn't answer or the video is private. */
record YouTubeVideo(String youtubeId, String url, String title, boolean isShort) {
}

/** Looks up a pasted link, so a new lesson or reflection starts with the video's own title. */
@RestController
class YouTubeController {

    private static final Logger log = LoggerFactory.getLogger(YouTubeController.class);

    private final RestClient client;
    private final String oembedUrl;

    YouTubeController(@Value("${app.youtube.oembed-url}") String oembedUrl) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(3000);
        requests.setReadTimeout(4000);
        this.client = RestClient.builder().requestFactory(requests).build();
        this.oembedUrl = oembedUrl;
    }

    @GetMapping("/admin/youtube")
    YouTubeVideo lookUp(@RequestParam String url) {
        String id = YouTubeLinks.videoId(url);
        return new YouTubeVideo(id, "https://youtu.be/" + id, title(id), url.contains("/shorts/"));
    }

    private String title(String id) {
        try {
            Map<?, ?> found = client.get().uri(oembedUrl + "?format=json&url={video}", "https://www.youtube.com/watch?v=" + id)
                    .retrieve().body(Map.class);
            return found != null && found.get("title") instanceof String title ? title : null;
        } catch (RestClientException unavailable) {
            log.info("YouTube gave no title for {}: {}", id, unavailable.getMessage());
            return null;
        }
    }
}
