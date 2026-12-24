package com.ryan.personal_website_backend.identity.internal;

import com.ryan.personal_website_backend.shared.ActivityNote;
import com.ryan.personal_website_backend.shared.BadRequestException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** With a stand-in for Cloudflare. */
class HumanCheckTest {

    private HttpServer cloudflare;
    private String asked;
    private int status = 200;
    private String verdict = "{\"success\":true}";

    @BeforeEach
    void start() throws Exception {
        cloudflare = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        cloudflare.createContext("/", exchange -> {
            asked = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] answer = verdict.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        cloudflare.start();
    }

    @AfterEach
    void stop() {
        cloudflare.stop(0);
    }

    @Test
    void onlyARealAnswerPasses() {
        assertThatCode(() -> check("secret").require(request("answer-1"))).doesNotThrowAnyException();
        assertThat(asked).contains("secret=secret", "response=answer-1", "remoteip=127.0.0.1");

        verdict = "{\"success\":false,\"error-codes\":[\"timeout-or-duplicate\"]}";
        assertThatThrownBy(() -> check("secret").require(request("used-before"))).isInstanceOf(BadRequestException.class);
        status = 400;
        verdict = "{\"success\":false,\"error-codes\":[\"invalid-input-response\"],\"messages\":[],\"metadata\":{\"result_with_testing_key\":true}}";
        assertThatThrownBy(() -> check("secret").require(request("made-up"))).isInstanceOf(BadRequestException.class);
        asked = null;
        assertThatThrownBy(() -> check("secret").require(request(null))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> check("secret").require(request("x".repeat(3000)))).isInstanceOf(BadRequestException.class);
        assertThat(asked).isNull();
    }

    @Test
    void aWrongKeyOrAProblemAtCloudflareLocksNobodyOut() {
        verdict = "{\"success\":false,\"error-codes\":[\"invalid-input-secret\"]}";
        MockHttpServletRequest noted = request("answer");
        assertThatCode(() -> check("wrong").require(noted)).doesNotThrowAnyException();
        assertThat(noted.getAttribute(ActivityNote.BROKEN)).asString().contains("TURNSTILE_SECRET_KEY"); // becomes a warning for the admin
        status = 503;
        assertThatCode(() -> check("secret").require(request("answer"))).doesNotThrowAnyException();
        stop();
        assertThatCode(() -> check("secret").require(request("answer"))).doesNotThrowAnyException();
    }

    @Test
    void itIsOffWithoutBothKeys() {
        assertThat(check("").siteKey()).isNull();
        assertThatCode(() -> check("").require(request(null))).doesNotThrowAnyException();
        assertThat(check("secret").siteKey()).isEqualTo("site");
    }

    private HumanCheck check(String secret) {
        return new HumanCheck("http://localhost:" + cloudflare.getAddress().getPort() + "/", "site", secret);
    }

    private static MockHttpServletRequest request(String answer) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (answer != null) request.addHeader(HumanCheck.HEADER, answer);
        return request;
    }
}
