package com.ryan.personal_website_backend.linkedin.internal;

import com.jayway.jsonpath.JsonPath;
import com.ryan.personal_website_backend.article.ArticleSnapshot;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Posts to a stand-in for LinkedIn, which also serves the article's pictures. */
class LinkedInPosterTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

    private HttpServer server;
    private LinkedInPoster poster;
    private final List<String> posts = new ArrayList<>();
    private final List<byte[]> uploads = new ArrayList<>();
    private final List<String> tokens = new ArrayList<>();
    private int uploadStatus = 201;
    private int statusWithPictures = 201;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        String address = "http://localhost:" + server.getAddress().getPort();
        server.createContext("/pictures/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith(".png")) answer(exchange, 200, PNG);
            else if (path.endsWith(".webp")) answer(exchange, 200, "RIFF....WEBP".getBytes());
            else answer(exchange, 404, new byte[0]);
        });
        server.createContext("/rest/images", exchange -> {
            String owner = JsonPath.read(body(exchange), "$.initializeUploadRequest.owner");
            assertThat(owner).isEqualTo("urn:li:person:me");
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            int number = uploads.size() + 1;
            answer(exchange, 200, "{\"value\":{\"uploadUrl\":\"%s/upload/%d?a=%%2Fb\",\"image\":\"urn:li:image:%d\"}}".formatted(address, number, number).getBytes());
        });
        server.createContext("/upload/", exchange -> {
            assertThat(exchange.getRequestMethod()).isEqualTo("PUT");
            assertThat(exchange.getRequestURI().getRawQuery()).isEqualTo("a=%2Fb");
            tokens.add(exchange.getRequestHeaders().getFirst("Authorization"));
            uploads.add(exchange.getRequestBody().readAllBytes());
            answer(exchange, uploadStatus, new byte[0]);
        });
        server.createContext("/rest/posts", exchange -> {
            String post = body(exchange);
            posts.add(post);
            exchange.getResponseHeaders().add("x-restli-id", "urn:li:share:" + posts.size());
            answer(exchange, post.contains("urn:li:image") ? statusWithPictures : 201, new byte[0]);
        });
        server.start();
        poster = new LinkedInPoster(address, "202603", address + "/");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static String body(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void answer(HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private String share(String markdown) {
        return poster.post(new ArticleSnapshot(UUID.randomUUID(), "T", markdown, List.of()), "urn:li:person:me", "secret");
    }

    @Test
    void picturesAreUploadedAndAttachedInOrder() {
        assertThat(share("![Students](/pictures/a.png)\n\n![](/pictures/b.png)")).isEqualTo("urn:li:share:1");
        assertThat(uploads).hasSize(2).allSatisfy(upload -> assertThat(upload).isEqualTo(PNG));
        assertThat(tokens).containsOnly("Bearer secret");
        assertThat(posts).hasSize(1);
        assertThat(JsonPath.<List<String>>read(posts.getFirst(), "$.content.multiImage.images[*].id")).containsExactly("urn:li:image:1", "urn:li:image:2");
        assertThat(JsonPath.<List<String>>read(posts.getFirst(), "$.content.multiImage.images[*].altText")).containsExactly("Students");
        assertThat(JsonPath.<String>read(posts.getFirst(), "$.commentary")).contains("Image 1: Students", "Image 2");
        assertThat(JsonPath.<String>read(posts.getFirst(), "$.author")).isEqualTo("urn:li:person:me");
    }

    @Test
    void aSinglePictureIsAttachedOnItsOwnAndNoneMeansNoContent() {
        share("![Students](/pictures/a.png)");
        assertThat(JsonPath.<String>read(posts.getFirst(), "$.content.media.id")).isEqualTo("urn:li:image:1");
        share("Only text");
        assertThat(posts.getLast()).doesNotContain("\"content\"");
    }

    @Test
    void picturesThatCantBeAttachedNeverStopThePost() {
        share("![Gone](/pictures/gone.jpg) ![Webp](/pictures/a.webp) ![Odd](not a url) ![Mail](mailto:a@b.c) ![Fine](/pictures/a.png)");
        assertThat(JsonPath.<String>read(posts.getLast(), "$.content.media.altText")).isEqualTo("Fine");
        uploadStatus = 500;
        assertThat(share("![Students](/pictures/a.png)")).isEqualTo("urn:li:share:2");
        assertThat(posts.getLast()).doesNotContain("\"content\"").contains("Image: Students");
    }

    @Test
    void aPostRejectedWithPicturesIsSentAsText() {
        statusWithPictures = 400;
        assertThat(share("![Students](/pictures/a.png)")).isEqualTo("urn:li:share:2");
        assertThat(posts).hasSize(2);
        assertThat(posts.getLast()).doesNotContain("\"content\"");

        // Anything else may already have been posted, so trying again could post it twice.
        statusWithPictures = 500;
        assertThatThrownBy(() -> share("![Students](/pictures/a.png)")).isInstanceOf(RestClientResponseException.class);
        assertThat(posts).hasSize(3);
    }

    @Test
    void linkedInTakesTwentyPicturesAtMost() {
        share(IntStream.range(0, 25).mapToObj(i -> "![P](/pictures/" + i + ".png)").collect(Collectors.joining("\n\n")));
        assertThat(JsonPath.<List<String>>read(posts.getFirst(), "$.content.multiImage.images[*].id")).hasSize(20);
    }
}
