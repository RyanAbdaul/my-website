package com.ryan.personal_website_backend;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Closing the site, the log of what visitors do, and the alerts about it. */
class SiteStatusAndLogIntegrationTest extends AdminTestSupport {

    private static final String OPEN = "{\"closed\":false,\"opensByItself\":false}";

    @AfterEach
    void openAgain() throws Exception {
        ok(as(admin, put("/admin/site/status"), OPEN));
    }

    @Test
    void aClosedSiteAnswersOnlyTheAdmin() throws Exception {
        String student = register("Mona", "mona@tools.test");
        mvc.perform(get("/site/status")).andExpect(jsonPath("$.closed").value(false));
        Instant friday = Instant.now().plus(Duration.ofDays(2));
        ok(as(admin, put("/admin/site/status"), "{\"closed\":true,\"messageAr\":\" راجعين قريب \",\"opensAt\":\"" + friday + "\",\"opensByItself\":false}"));

        mvc.perform(get("/site/status")).andExpect(status().isOk()).andExpect(jsonPath("$.closed").value(true)).andExpect(jsonPath("$.messageAr").value("راجعين قريب"));
        mvc.perform(get("/courses")).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.closed").value(true)).andExpect(header().exists("Retry-After"));
        as(student, get("/enrollments/me")).andExpect(status().isServiceUnavailable());
        mvc.perform(post("/auth/students").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isServiceUnavailable());
        mvc.perform(post("/services/requests/" + java.util.UUID.randomUUID() + "/agree")).andExpect(status().isServiceUnavailable());
        as(student, get("/admin/courses")).andExpect(status().isForbidden());

        // The admin still gets in, sees everything, and the server counts as alive.
        ok(login("admin@tools.test", "password123"));
        as(admin, get("/courses")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/auth/options")).andExpect(status().isOk()); // the admin's sign-in needs it

        ok(as(admin, put("/admin/site/status"), OPEN));
        mvc.perform(get("/courses")).andExpect(status().isOk());
    }

    @Test
    void aClosedSiteOpensByItselfOnlyWhenAsked() throws Exception {
        String soon = Instant.now().plusMillis(1500).toString();
        ok(as(admin, put("/admin/site/status"), "{\"closed\":true,\"opensAt\":\"" + soon + "\",\"opensByItself\":true}"));
        mvc.perform(get("/courses")).andExpect(status().isServiceUnavailable());
        await().untilAsserted(() -> mvc.perform(get("/courses")).andExpect(status().isOk()));

        as(admin, put("/admin/site/status"), "{\"closed\":true,\"opensAt\":\"2020-01-01T00:00:00Z\",\"opensByItself\":false}").andExpect(status().isBadRequest());
        as(admin, put("/admin/site/status"), "{\"closed\":true,\"opensByItself\":true}").andExpect(status().isBadRequest());
        as(register("Mona", "mona@tools.test"), put("/admin/site/status"), "{\"closed\":true,\"opensByItself\":false}").andExpect(status().isForbidden());
    }

    @Test
    void theLogTellsWhoDidWhat() throws Exception {
        String mona = register("Mona", "mona@tools.test");
        login("mona@tools.test", "wrong-password").andExpect(status().isUnauthorized());
        ok(login("mona@tools.test", "password123"));
        String events = """
                {"events":[{"type":"VIEW","label":"Courses","path":"/courses","ago":900},{"type":"CLICK","label":"Log in","path":"/courses","ago":300},{"type":"SIGN_OUT"}]}""";
        as(admin, post("/site/events"), events.replace(",{\"type\":\"SIGN_OUT\"}", "")).andExpect(status().isNoContent()); // not written down
        as(mona, post("/site/events").header("X-Visit", "0b9f2a34-1111-2222-3333-444455556666").header("X-Visitor-Address", "41.32.1.9").header("X-Forwarded-For", "172.64.0.7")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/140.0 Mobile Safari/537.36"), events).andExpect(status().isNoContent());
        mvc.perform(post("/site/events").contentType(MediaType.APPLICATION_JSON).content("{\"events\":[{\"type\":\"HACK\"}]}")).andExpect(status().is4xxClientError());

        log("SIGN_IN").andExpect(jsonPath("$.items[0].action").value("Signed out")).andExpect(jsonPath("$.items[0].name").value("Mona"))
                .andExpect(jsonPath("$.items[1].action").value("Signed in")).andExpect(jsonPath("$.items[1].actor").value("mona@tools.test"))
                .andExpect(jsonPath("$.items[2].action").value("Wrong password")).andExpect(jsonPath("$.items[2].item").value("mona@tools.test"));
        log("BROWSING").andExpect(jsonPath("$.items", hasSize(2))).andExpect(jsonPath("$.items[0].item").value("Log in")).andExpect(jsonPath("$.items[0].device").value("Chrome on Android"))
                .andExpect(jsonPath("$.items[0].address").value("41.32.1.9"));
        log("").andExpect(jsonPath("$.items[*].kind").value(not(hasItem("BROWSING"))));
        as(admin, get("/admin/log?kind=ALL&q=0b9f2a34")).andExpect(jsonPath("$.items", hasSize(3)));

        ok(as(admin, put("/admin/site/social"), "{\"links\":[]}"));
        log("ADMIN").andExpect(jsonPath("$.items[0].action").value("Changed the social links"));
        as(mona, get("/admin/log")).andExpect(status().isForbidden());
        // Never the password that was typed.
        as(admin, get("/admin/log?kind=ALL&q=wrong-password")).andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void theAdminIsWarnedOnceAboutGuessingAndMoneyChanges() throws Exception {
        jdbc.update("DELETE FROM admin_notifications");
        for (int i = 0; i < 5; i++) login("admin@tools.test", "guess-" + i).andExpect(status().isUnauthorized());
        String snoop = register("Snoop", "snoop@tools.test");
        for (int i = 0; i < 4; i++) as(snoop, get("/admin/students")).andExpect(status().isForbidden());
        for (int i = 0; i < 6; i++) as(snoop, post("/access-codes/redeem"), "{\"code\":\"BASH-AAAA-000" + i + "\"}").andExpect(status().isBadRequest());
        ok(as(admin, put("/admin/payment-settings"), "{\"instapay\":{\"on\":true,\"address\":\"ryan@instapay\"},\"vodafoneCash\":{\"on\":false}}"));

        await().untilAsserted(() -> {
            List<String> titles = jdbc.queryForList("SELECT title FROM admin_notifications WHERE type = 'SECURITY'", String.class);
            org.assertj.core.api.Assertions.assertThat(titles).containsExactlyInAnyOrder("Someone may be trying to get into your account",
                    "Someone is trying to use the admin panel", "Someone keeps guessing access codes", "Your payment details were changed");
        });
        log("PROBLEM").andExpect(jsonPath("$.items[0].action").value("Tried to use the admin panel")).andExpect(jsonPath("$.items[0].actor").value("snoop@tools.test"));
        log("LEARNING").andExpect(jsonPath("$.items[0].item").value(containsString("BASH-AAAA"))).andExpect(jsonPath("$.items[0].status").value(400));
        jdbc.update("DELETE FROM payment_settings");
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private ResultActions log(String kind) throws Exception {
        return as(admin, get("/admin/log?kind=" + kind)).andExpect(status().isOk());
    }
}
