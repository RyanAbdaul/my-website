package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** "Forgot password" from the request to signing in with the new password, with a mail server that only collects. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, PasswordResetIntegrationTest.CollectingMail.class})
@TestPropertySource(properties = {
        "spring.mail.host=mail.test.local",
        "app.mail.from=Academy <academy@test.local>",
        "app.public-site-url=https://academy.test.local",
        "app.private-upload-dir=target/test-private-uploads",
        "app.upload-dir=target/test-uploads",
        "app.rate-limit.strict.requests=1000",
})
class PasswordResetIntegrationTest {

    private static final Queue<MimeMessage> INBOX = new ConcurrentLinkedQueue<>();

    @TestConfiguration(proxyBeanMethods = false)
    static class CollectingMail {
        @Bean
        @Primary
        JavaMailSender collectingMailSender() {
            return new JavaMailSenderImpl() {
                @Override
                protected void doSend(MimeMessage[] messages, Object[] originals) {
                    INBOX.addAll(List.of(messages));
                }
            };
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    String oldSession;

    @BeforeEach
    void freshAccount() throws Exception {
        INBOX.clear();
        jdbc.update("DELETE FROM users WHERE email LIKE '%@reset.test'");
        oldSession = JsonPath.read(send("/auth/students",
                "{\"name\":\"Mona\",\"email\":\"mona@reset.test\",\"password\":\"old-password\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.token");
    }

    @Test
    void resetsThePasswordOnceAndSignsOutOldSessions() throws Exception {
        mvc.perform(get("/auth/options")).andExpect(status().isOk()).andExpect(jsonPath("$.passwordReset").value(true));
        send("/auth/password-reset", "{\"email\":\"MONA@reset.test\"}").andExpect(status().isNoContent());
        String token = tokenFromNextEmail("mona@reset.test");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM password_reset_tokens WHERE token_hash = ?", Integer.class, token)).isZero();

        confirm(token, "short").andExpect(status().isBadRequest());
        Thread.sleep(1100); // Sign-in times have whole seconds.
        String newSession = JsonPath.read(confirm(token, "new-password").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");

        login("old-password").andExpect(status().isUnauthorized());
        login("new-password").andExpect(status().isOk());
        me(newSession).andExpect(status().isOk());
        me(oldSession).andExpect(status().isUnauthorized());
        confirm(token, "third-password").andExpect(status().isBadRequest());
    }

    @Test
    void neverRevealsWhetherAnAccountExists() throws Exception {
        send("/auth/password-reset", "{\"email\":\"nobody@reset.test\"}").andExpect(status().isNoContent());
        send("/auth/password-reset", "{\"email\":\"mona@reset.test\"}").andExpect(status().isNoContent());
        tokenFromNextEmail("mona@reset.test");
        assertThat(INBOX).isEmpty();
    }

    @Test
    void expiredAndInventedLinksAreRefused() throws Exception {
        send("/auth/password-reset", "{\"email\":\"mona@reset.test\"}").andExpect(status().isNoContent());
        String token = tokenFromNextEmail("mona@reset.test");
        jdbc.update("UPDATE password_reset_tokens SET expires_at = now() - interval '1 second'");
        confirm(token, "new-password").andExpect(status().isBadRequest());
        confirm("made-up", "new-password").andExpect(status().isBadRequest());
        login("old-password").andExpect(status().isOk());
    }

    @Test
    void oneAccountCannotBeFloodedWithEmails() throws Exception {
        send("/auth/password-reset", "{\"email\":\"mona@reset.test\"}").andExpect(status().isNoContent());
        tokenFromNextEmail("mona@reset.test");
        send("/auth/password-reset", "{\"email\":\"mona@reset.test\"}").andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM password_reset_tokens", Integer.class)).isEqualTo(1);
    }

    @Test
    void theEmailIsInTheVisitorsLanguage() throws Exception {
        send("/auth/password-reset", "{\"email\":\"mona@reset.test\",\"language\":\"ar\"}").andExpect(status().isNoContent());
        await().atMost(Duration.ofSeconds(5)).until(() -> !INBOX.isEmpty());
        assertThat(INBOX.poll().getSubject()).contains("كلمة السر");
    }

    // ------------------------------------------------------------ helpers

    private String tokenFromNextEmail(String recipient) throws Exception {
        await().atMost(Duration.ofSeconds(5)).until(() -> !INBOX.isEmpty());
        MimeMessage message = INBOX.poll();
        assertThat(message.getAllRecipients()).extracting(Object::toString).containsExactly(recipient);
        var bytes = new ByteArrayOutputStream();
        message.writeTo(bytes);
        String raw = bytes.toString(StandardCharsets.UTF_8).replace("=\r\n", "").replace("=3D", "=");
        Matcher link = Pattern.compile("https://academy\\.test\\.local/auth\\?mode=reset#token=([\\w-]{40,})").matcher(raw);
        assertThat(link.find()).as("reset link in the email").isTrue();
        return link.group(1);
    }

    private ResultActions confirm(String token, String password) throws Exception {
        return send("/auth/password-reset/confirm", "{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}");
    }

    private ResultActions login(String password) throws Exception {
        return send("/auth/login", "{\"email\":\"mona@reset.test\",\"password\":\"" + password + "\"}");
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token));
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
