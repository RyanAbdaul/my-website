package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import com.ryan.personal_website_backend.notification.internal.CollectingPush;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** One application and database for the admin tools' tests, with mail and push services that only collect. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, CollectingPush.class, AdminTestSupport.CollectingMail.class})
@TestPropertySource(properties = {
        "app.payments.vodafone-cash.number=01000000000",
        "spring.mail.host=mail.test.local",
        "app.mail.from=Academy <academy@test.local>",
        "app.public-site-url=https://academy.test.local",
        "app.private-upload-dir=target/test-private-uploads",
        "app.upload-dir=target/test-uploads",
        "app.rate-limit.strict.requests=1000",
        "app.youtube.oembed-url=http://localhost:1/oembed",
        "app.exchange-rate-url=http://localhost:1/rate",
})
abstract class AdminTestSupport {

    static final Queue<MimeMessage> INBOX = new ConcurrentLinkedQueue<>();

    @TestConfiguration(proxyBeanMethods = false)
    static class CollectingMail {
        @Bean
        @Primary
        JavaMailSender collectingAdminMail() {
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
    String admin;

    @BeforeEach
    void signInAdmin() throws Exception {
        INBOX.clear();
        CollectingPush.DELIVERED.clear();
        jdbc.update("DELETE FROM users WHERE email LIKE '%@tools.test'");
        for (String table : List.of("site_log", "pins", "social_links", "events", "shorts", "articles", "courses", "payment_requests", "push_subscriptions", "saved_replies", "service_requests", "admin_activity", "backup_runs", "payment_settings")) {
            jdbc.update("DELETE FROM " + table);
        }
        jdbc.update("DELETE FROM service_packages WHERE deleted_at IS NOT NULL"); // a migration put one in the trash
        register("Admin", "admin@tools.test");
        jdbc.update("INSERT INTO user_authorities (user_id, authority) SELECT id, 'ROLE_ADMIN' FROM users WHERE email = 'admin@tools.test'");
        // Not the first time from here, so signing in raises no alert.
        jdbc.update("INSERT INTO site_log (id, happened_at, kind, action, actor, address) VALUES (gen_random_uuid(), now() - interval '1 day', 'SIGN_IN', 'Signed in', 'admin@tools.test', '127.0.0.1')");
        admin = JsonPath.read(ok(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@tools.test\",\"password\":\"password123\"}"))), "$.token");
    }

    String register(String name, String email) throws Exception {
        return JsonPath.read(ok(mvc.perform(post("/auth/students").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"password123\"}"))), "$.token");
    }

    ResultActions as(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    ResultActions as(String token, MockHttpServletRequestBuilder request, String json) throws Exception {
        return as(token, request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    static String ok(ResultActions result) throws Exception {
        return result.andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
    }

    static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(ok(result), path);
    }
}
