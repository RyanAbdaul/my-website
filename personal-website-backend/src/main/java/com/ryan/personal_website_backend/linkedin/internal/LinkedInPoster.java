package com.ryan.personal_website_backend.linkedin.internal;

import com.ryan.personal_website_backend.article.ArticleSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Puts an article on LinkedIn: its text, with its pictures attached below. */
@Component
class LinkedInPoster {

    private static final Logger log = LoggerFactory.getLogger(LinkedInPoster.class);
    private static final int MAX_PICTURES = 20;
    private static final int MAX_PICTURE_BYTES = 10 * 1024 * 1024;

    private final RestClient client;
    private final String apiUrl;
    private final String apiVersion;
    private final String siteUrl;

    LinkedInPoster(@Value("${app.linkedin.api-url:https://api.linkedin.com}") String apiUrl,
                   @Value("${app.linkedin.api-version:202603}") String apiVersion,
                   @Value("${app.public-site-url}") String siteUrl) {
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(10_000);
        requests.setReadTimeout(30_000);
        this.client = RestClient.builder().requestFactory(requests).build();
        this.apiUrl = apiUrl;
        this.apiVersion = apiVersion;
        this.siteUrl = siteUrl.replaceAll("/$", "");
    }

    /** @return the new post's URN */
    String post(ArticleSnapshot article, String author, String accessToken) {
        Map<String, Map<String, String>> attached = new LinkedHashMap<>();
        for (LinkedInText.Picture picture : LinkedInText.pictures(article.content())) {
            if (attached.size() == MAX_PICTURES) break;
            try {
                String image = upload(download(picture.address()), author, accessToken);
                attached.put(picture.address(), picture.description().isBlank()
                        ? Map.of("id", image)
                        : Map.of("id", image, "altText", picture.description()));
            } catch (Exception exception) {
                // A missing picture is better than no post.
                log.warn("Left a picture out of the LinkedIn post of article {}: {}", article.id(), exception.getMessage());
            }
        }
        try {
            return send(article, attached, author, accessToken);
        } catch (HttpClientErrorException.BadRequest rejected) {
            // Only a clear refusal is tried again: after any other error the post may exist already.
            if (attached.isEmpty()) throw rejected;
            log.warn("LinkedIn refused article {} with pictures, sending its text only: {}", article.id(), rejected.getMessage());
            return send(article, Map.of(), author, accessToken);
        }
    }

    private String send(ArticleSnapshot article, Map<String, Map<String, String>> attached, String author, String accessToken) {
        Map<String, Object> post = new LinkedHashMap<>();
        post.put("author", author);
        post.put("commentary", LinkedInText.compose(article, siteUrl + "/articles/" + article.id(), List.copyOf(attached.keySet())));
        post.put("visibility", "PUBLIC");
        post.put("distribution", Map.of(
                "feedDistribution", "MAIN_FEED",
                "targetEntities", List.of(),
                "thirdPartyDistributionChannels", List.of()));
        List<Map<String, String>> images = new ArrayList<>(attached.values());
        if (images.size() == 1) post.put("content", Map.of("media", images.getFirst()));
        else if (!images.isEmpty()) post.put("content", Map.of("multiImage", Map.of("images", images)));
        post.put("lifecycleState", "PUBLISHED");
        post.put("isReshareDisabledByAuthor", false);
        return request("/rest/posts", post, accessToken).retrieve().toBodilessEntity().getHeaders().getFirst("x-restli-id");
    }

    private String upload(byte[] picture, String owner, String accessToken) {
        Map<?, ?> answer = request("/rest/images?action=initializeUpload",
                Map.of("initializeUploadRequest", Map.of("owner", owner)), accessToken).retrieve().body(Map.class);
        if (answer == null || !(answer.get("value") instanceof Map<?, ?> value)
                || !(value.get("uploadUrl") instanceof String uploadUrl) || !(value.get("image") instanceof String image)) {
            throw new IllegalStateException("LinkedIn gave no place to upload to");
        }
        client.put().uri(URI.create(uploadUrl))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(picture).retrieve().toBodilessEntity();
        return image;
    }

    private RestClient.RequestHeadersSpec<?> request(String path, Object body, String accessToken) {
        return client.post().uri(URI.create(apiUrl + path))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header("Linkedin-Version", apiVersion)
                .header("X-Restli-Protocol-Version", "2.0.0")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    /** Pictures uploaded to this site have addresses without a domain. */
    private byte[] download(String address) {
        URI uri = URI.create(siteUrl + "/").resolve(address);
        if (!"https".equals(uri.getScheme()) && !"http".equals(uri.getScheme())) throw new IllegalArgumentException("Not a web address: " + address);
        byte[] picture = client.get().uri(uri).exchange((request, response) -> {
            if (!response.getStatusCode().is2xxSuccessful()) throw new IllegalStateException(uri + " answered " + response.getStatusCode());
            return response.getBody().readNBytes(MAX_PICTURE_BYTES + 1);
        });
        if (picture.length > MAX_PICTURE_BYTES) throw new IllegalStateException(uri + " is too large");
        if (!isSupported(picture)) throw new IllegalStateException(uri + " is not a JPG, PNG or GIF");
        return picture;
    }

    /** By their first bytes; LinkedIn takes nothing else. */
    private static boolean isSupported(byte[] file) {
        if (file.length < 4) return false;
        int start = (file[0] & 0xFF) << 24 | (file[1] & 0xFF) << 16 | (file[2] & 0xFF) << 8 | file[3] & 0xFF;
        return start >>> 8 == 0xFFD8FF || start == 0x89504E47 || start == 0x47494638;
    }
}
