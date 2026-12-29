package com.ryan.personal_website_backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Problems found in the check of the whole app on 2026-12-28, so they stay fixed. */
class SafetyIntegrationTest extends AdminTestSupport {

    private static final String PASSWORD_IN_THE_REPOSITORY = "$2a$10$SZAmEcK.0sC1.woH7laR4uqzpKy6Yi94yMn..hmMaj7o8PZni2wra";

    @Test
    void aNewPasswordSignsOutEveryOtherDevice() throws Exception {
        String stolen = register("Mona", "mona@tools.test");
        Thread.sleep(1100); // Sign-in times have whole seconds.
        as(stolen, put("/account/password"), "{\"currentPassword\":\"wrong\",\"newPassword\":\"new-password\"}").andExpect(status().isBadRequest());
        as(stolen, get("/account")).andExpect(status().isOk());

        String mine = read(as(stolen, put("/account/password"), "{\"currentPassword\":\"password123\",\"newPassword\":\"new-password\"}"), "$.token");
        as(mine, get("/account")).andExpect(status().isOk());
        as(stolen, get("/account")).andExpect(status().isUnauthorized());
    }

    @Test
    void aFloodFromBrowsersCannotHideWrongPasswords(@Autowired ApplicationContext app) throws Exception {
        String clicks = "{\"events\":[" + String.join(",", java.util.Collections.nCopies(40, "{\"type\":\"SIGN_OUT\"}")) + "]}";
        for (int i = 0; i < 80; i++) ok(mvc.perform(post("/site/events").contentType("application/json").content(clicks)));
        mvc.perform(post("/auth/login").contentType("application/json").content("{\"email\":\"admin@tools.test\",\"password\":\"guess\"}")).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM site_log WHERE action = 'Wrong password'", Integer.class)).isEqualTo(1);
        ReflectionTestUtils.invokeMethod(app.getBean("siteLog"), "nextMinute"); // or the next test's clicks would still be over the limit
    }

    @Test
    void aPaymentIsApprovedOnlyOnce() throws Exception {
        String client = register("Client", "client@tools.test");
        String id = read(mvc.perform(multipart("/services/requests").header("Authorization", "Bearer " + client).param("service", "BUG_FIX").param("fullName", "Client").param("phone", "01012345678")
                .param("email", "client@tools.test").param("description", "It is broken")), "$.id");
        jdbc.update("UPDATE service_requests SET amount_due = 1000, status = 'IN_PROGRESS', agreed_at = now() WHERE id = ?", UUID.fromString(id));
        String payment = read(mvc.perform(multipart("/payments/services/" + id).file(new MockMultipartFile("receipt", "r.png", "image/png", new byte[]{1}))
                .param("method", "VODAFONE_CASH").param("senderAccount", "01012345678")), "$.payments[0].id");
        jdbc.update("UPDATE payment_requests SET amount = 300 WHERE id = ?", UUID.fromString(payment));

        List<Callable<Integer>> clicks = java.util.Collections.nCopies(6, () ->
                as(admin, post("/admin/payments/" + payment + "/approve")).andReturn().getResponse().getStatus());
        List<Integer> answers = new ArrayList<>();
        try (var threads = Executors.newFixedThreadPool(6)) {
            for (Future<Integer> answer : threads.invokeAll(clicks)) answers.add(answer.get());
        }
        assertThat(answers).containsExactlyInAnyOrder(200, 409, 409, 409, 409, 409);
        assertThat(jdbc.queryForObject("SELECT amount_due FROM service_requests WHERE id = ?", Integer.class, UUID.fromString(id))).isEqualTo(700);
    }

    @Test
    void anAdminWithoutAStudentProfileCanUseTheSite() throws Exception {
        String course = read(as(admin, post("/admin/courses"), "{\"title\":\"SQL\",\"description\":\"x\",\"price\":0,\"status\":\"ACTIVE\"}"), "$.id");
        jdbc.update("DELETE FROM students WHERE user_id = (SELECT id FROM users WHERE email = 'admin@tools.test')");
        as(admin, get("/events")).andExpect(status().isOk());
        as(admin, get("/courses/" + course + "/curriculum")).andExpect(status().isOk());
    }

    @Test
    void thePasswordInTheRepositoryIsRetiredWithoutLockingAnyoneOut() throws Exception {
        String migration = new ClassPathResource("db/migration/V80__retire_the_password_in_the_repository.sql").getContentAsString(StandardCharsets.UTF_8);
        String known = "SELECT COUNT(*) FROM users WHERE password = '" + PASSWORD_IN_THE_REPOSITORY + "'";
        jdbc.update("UPDATE users SET password = ? WHERE email = 'ryan@bashmobarmeg.local'", PASSWORD_IN_THE_REPOSITORY);

        jdbc.update("UPDATE user_authorities SET authority = 'ROLE_PAUSED' WHERE authority = 'ROLE_ADMIN' AND user_id = (SELECT id FROM users WHERE email = 'admin@tools.test')");
        jdbc.update(migration);
        assertThat(jdbc.queryForObject(known, Integer.class)).as("the only admin is left alone").isEqualTo(1);

        jdbc.update("UPDATE user_authorities SET authority = 'ROLE_ADMIN' WHERE authority = 'ROLE_PAUSED'");
        jdbc.update(migration);
        assertThat(jdbc.queryForObject(known, Integer.class)).isZero();
        as(admin, get("/account")).andExpect(status().isOk());
    }
}
