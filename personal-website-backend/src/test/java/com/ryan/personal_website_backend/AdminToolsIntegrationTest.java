package com.ryan.personal_website_backend;

import com.ryan.personal_website_backend.notification.internal.CollectingPush;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Today, phone alerts, saved replies, pins, events and the activity log. */
class AdminToolsIntegrationTest extends AdminTestSupport {

    /** Real keys from the standard's example; any phone would send something like it. */
    private static final String PHONE = """
            {"endpoint":"https://push.example/%s","p256dh":"BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4",
             "auth":"BTBZMqHH6r4Tts7J_aSIgg","device":"iPhone"}""";

    @Autowired
    ApplicationContext context;

    @Test
    void pinnedTabsStayInTheirOrder() throws Exception {
        as(admin, get("/admin/menu")).andExpect(jsonPath("$.pinned").isEmpty());
        as(admin, put("/admin/menu"), "{\"pinned\":[\"requests\",\"payments\",\"requests\"]}").andExpect(jsonPath("$.pinned[0]").value("requests")).andExpect(jsonPath("$.pinned.length()").value(2));
        as(admin, get("/admin/menu")).andExpect(jsonPath("$.pinned[1]").value("payments"));
        as(admin, put("/admin/menu"), "{\"pinned\":[\"payments\"]}").andExpect(jsonPath("$.pinned.length()").value(1));
        as(admin, put("/admin/menu"), "{\"pinned\":[\"../x\"]}").andExpect(status().isBadRequest());
        as(register("Mona", "mona@tools.test"), get("/admin/menu")).andExpect(status().isForbidden());
    }

    @Test
    void todayListsWhoIsWaitingOldestFirstAndDraftsSeparately() throws Exception {
        String course = course("Java", "300", "ACTIVE");
        course("Half done", "0", "DRAFT");
        ok(as(admin, post("/admin/articles"), "{\"title\":\"Draft text\",\"content\":\"x\",\"draft\":true}"));
        String first = pay(register("Mona", "mona@tools.test"), course);
        String second = pay(register("Omar", "omar@tools.test"), course);
        jdbc.update("UPDATE payment_requests SET created_at = now() - interval '3 days' WHERE id = ?::uuid", second);

        as(admin, get("/admin/today"))
                .andExpect(jsonPath("$.waiting[*].kind").value(org.hamcrest.Matchers.contains("PAYMENT", "PAYMENT")))
                .andExpect(jsonPath("$.waiting[0].title").value("Omar, 300 EGP"))
                .andExpect(jsonPath("$.waiting[0].link").value("/admin/payments/" + second))
                .andExpect(jsonPath("$.drafts[*].kind").value(org.hamcrest.Matchers.containsInAnyOrder("DRAFT_COURSE", "DRAFT_ARTICLE")))
                .andExpect(jsonPath("$.lastBackup").isEmpty());

        // A rejected payment stays until the money went back.
        ok(as(admin, post("/admin/payments/" + first + "/reject"), "{\"reason\":\"Wrong amount\"}"));
        ok(as(admin, post("/admin/payments/" + second + "/approve")));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting", hasSize(1))).andExpect(jsonPath("$.waiting[0].kind").value("REFUND"));
        ok(as(admin, post("/admin/payments/" + first + "/refund"), "{}"));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting", hasSize(0)));

        jdbc.update("INSERT INTO backup_runs (ok, detail) VALUES (true, 'restored')");
        as(admin, get("/admin/today")).andExpect(jsonPath("$.lastBackup.ok").value(true));
    }

    @Test
    void aNewPaymentAlertsEveryPhoneAndForgetsTheOnesThatLeft() throws Exception {
        for (String phone : List.of("gone", "mine")) ok(as(admin, post("/admin/push/subscriptions"), PHONE.formatted(phone)));
        ok(as(admin, post("/admin/push/subscriptions"), PHONE.formatted("mine"))); // the same phone again
        as(admin, get("/admin/push")).andExpect(jsonPath("$.devices", hasSize(2)));

        pay(register("Mona", "mona@tools.test"), course("Java", "300", "ACTIVE"));
        await().untilAsserted(() -> assertThat(CollectingPush.DELIVERED).containsExactly("https://push.example/mine"));
        await().untilAsserted(() -> as(admin, get("/admin/push")).andExpect(jsonPath("$.devices", hasSize(1))));
        as(admin, post("/admin/push/test")).andExpect(jsonPath("$.delivered").value(1));

        String key = read(as(admin, get("/admin/push")), "$.publicKey");
        assertThat(AdminTestSupport.<String>read(as(admin, get("/admin/push")), "$.publicKey")).isEqualTo(key).hasSize(87);
        as(admin, post("/admin/push/subscriptions"), PHONE.formatted("x").replace("https://push", "http://push")).andExpect(status().isBadRequest());
        as(admin, post("/admin/push/subscriptions"), PHONE.formatted("x").replace("BCVx", "????")).andExpect(status().isBadRequest());
    }

    /** The site has one owner: whichever admin account saves the profile, visitors see it. */
    @Test
    void everyAdminEditsTheSamePublicProfile() throws Exception {
        String profile = "{\"name\":\"Ryan\",\"headline\":\"%s\"}";
        ok(as(admin, put("/admin/profile"), profile.formatted("Teacher")));
        String second = register("Second", "second@tools.test");
        jdbc.update("INSERT INTO user_authorities (user_id, authority) SELECT id, 'ROLE_ADMIN' FROM users WHERE email = 'second@tools.test'");
        second = read(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"second@tools.test\",\"password\":\"password123\"}")), "$.token");

        as(second, get("/admin/profile")).andExpect(jsonPath("$.headline").value("Teacher"));
        ok(as(second, put("/admin/profile"), profile.formatted("Engineer")));
        mvc.perform(get("/profile")).andExpect(jsonPath("$.headline").value("Engineer"));
        as(admin, get("/admin/profile")).andExpect(jsonPath("$.headline").value("Engineer"));

        // The photo's size and place; saving without them changes nothing.
        String placed = "{\"name\":\"Ryan\",\"photoPlace\":{\"size\":%s,\"x\":45,\"y\":104.5}}";
        mvc.perform(get("/profile")).andExpect(jsonPath("$.photoPlace.size").value(100.0));
        ok(as(admin, put("/admin/profile"), placed.formatted("85")));
        ok(as(admin, put("/admin/profile"), profile.formatted("Engineer")));
        mvc.perform(get("/profile")).andExpect(jsonPath("$.photoPlace.size").value(85.0)).andExpect(jsonPath("$.photoPlace.y").value(104.5));
        as(admin, put("/admin/profile"), placed.formatted("900")).andExpect(status().isBadRequest());

        // The switch for the animated timeline stays as it is when the profile is saved.
        mvc.perform(get("/profile")).andExpect(jsonPath("$.animatedTimeline").value(true));
        ok(as(admin, put("/admin/profile/animated-timeline"), "{\"animated\":false}"));
        ok(as(admin, put("/admin/profile"), profile.formatted("Engineer")));
        mvc.perform(get("/profile")).andExpect(jsonPath("$.animatedTimeline").value(false)).andExpect(jsonPath("$.photoPlace.size").value(85.0));
        mvc.perform(put("/admin/profile/animated-timeline").contentType(MediaType.APPLICATION_JSON).content("{\"animated\":true}")).andExpect(status().isUnauthorized());
    }

    @Test
    void savedRepliesAndVideoLookup() throws Exception {
        String reply = "{\"title\":\"NOT IN\",\"body\":\"NOT IN fails with NULLs.\"}";
        String id = read(as(admin, post("/admin/saved-replies"), reply), "$[0].id");
        as(admin, post("/admin/saved-replies"), reply).andExpect(status().isConflict());
        as(admin, delete("/admin/saved-replies/" + id)).andExpect(jsonPath("$", hasSize(0)));

        // YouTube can't be reached here, which must not stop the admin from adding the video.
        as(admin, get("/admin/youtube").param("url", "https://youtube.com/shorts/abcdefghijk?si=x")).andExpect(status().isOk())
                .andExpect(jsonPath("$.youtubeId").value("abcdefghijk")).andExpect(jsonPath("$.isShort").value(true)).andExpect(jsonPath("$.title").isEmpty());
        as(admin, get("/admin/youtube").param("url", "https://evil.example/abcdefghijk")).andExpect(status().isBadRequest());
    }

    @Test
    void socialLinksKeepTheirOrderAndHiddenOnesStayPrivate() throws Exception {
        String tiktok = social("TikTok", "https://www.tiktok.com/@ryan", "pixel:tiktok", "#111111", true);
        String github = social("GitHub", "https://github.com/ryan", "/api/uploads/site/cat.webp", "#8328E6", true);
        String hidden = social("X", "https://x.com/ryan", "pixel:x", "#000000", false);
        ok(as(admin, put("/admin/site/social"), "{\"links\":[" + tiktok + "," + hidden + "," + github + "]}"));
        mvc.perform(get("/site/social")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("TikTok")).andExpect(jsonPath("$[1].color").value("#8328e6"));
        as(admin, get("/admin/site/social")).andExpect(jsonPath("$", hasSize(3))).andExpect(jsonPath("$[1].visible").value(false));

        ok(as(admin, put("/admin/site/social"), "{\"links\":[" + github + "," + tiktok + "]}")); // reordered, one removed
        mvc.perform(get("/site/social")).andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[0].name").value("GitHub"));
        as(admin, get("/admin/activity")).andExpect(content().string(containsString("Changed the social links")));

        for (String bad : List.of(social("X", "javascript:alert(1)", "pixel:x", "#000000", true), social("X", "", "pixel:x", "#000000", true),
                social("X", "https://x.com", "pixel:x", "red;}", true), social("X", "https://x.com", "javascript:x", "#000000", true))) {
            as(admin, put("/admin/site/social"), "{\"links\":[" + bad + "]}").andExpect(status().isBadRequest());
        }
        String student = register("Student", "social@tools.test");
        as(student, put("/admin/site/social"), "{\"links\":[]}").andExpect(status().isForbidden());
        mvc.perform(get("/site/social")).andExpect(jsonPath("$", hasSize(2)));
        ok(as(admin, put("/admin/site/social"), "{\"links\":[]}"));
        mvc.perform(get("/site/social")).andExpect(jsonPath("$", hasSize(0)));
    }

    private static String social(String name, String url, String icon, String color, boolean visible) {
        return "{\"name\":\"%s\",\"url\":\"%s\",\"icon\":\"%s\",\"color\":\"%s\",\"visible\":%s}".formatted(name, url, icon, color, visible);
    }

    @Test
    void pinsShowOnlyWhatVisitorsMaySee() throws Exception {
        String course = course("Java", "0", "ACTIVE");
        String draft = course("Draft", "0", "DRAFT");
        as(admin, put("/admin/pins"), pin("COURSE", draft, true, null)).andExpect(status().isBadRequest());
        ok(as(admin, put("/admin/pins"), pin("COURSE", course, false, null)));
        ok(as(admin, put("/admin/pins"), pin("COURSE", course, true, null))); // changes the pin, doesn't add one
        mvc.perform(get("/site/pins")).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].title").value("Java"))
                .andExpect(jsonPath("$[0].link").value("/courses/" + course)).andExpect(jsonPath("$[0].onHome").value(true));

        ok(as(admin, delete("/admin/courses/" + course)));
        mvc.perform(get("/site/pins")).andExpect(jsonPath("$", hasSize(0)));
        as(admin, get("/admin/pins")).andExpect(jsonPath("$[0].visible").value(false));

        ok(as(admin, put("/admin/pins"), "{\"kind\":\"ANNOUNCEMENT\",\"title\":\"Sale\",\"link\":\"/courses\"}"));
        as(admin, put("/admin/pins"), "{\"kind\":\"ANNOUNCEMENT\",\"title\":\"x\",\"link\":\"javascript:alert(1)\"}").andExpect(status().isBadRequest());
        as(admin, put("/admin/pins"), "{\"kind\":\"ANNOUNCEMENT\",\"title\":\"x\",\"link\":\"//evil.example\"}").andExpect(status().isBadRequest());
        as(admin, put("/admin/pins"), "{\"kind\":\"ANNOUNCEMENT\",\"title\":\" \"}").andExpect(status().isBadRequest());
        as(admin, put("/admin/pins"), pin("COURSE", course, true, "2020-01-01T00:00:00Z")).andExpect(status().isBadRequest());
        mvc.perform(get("/site/pins")).andExpect(jsonPath("$[*].kind").value(org.hamcrest.Matchers.contains("ANNOUNCEMENT")));
        jdbc.update("UPDATE pins SET until = now() - interval '1 minute'");
        mvc.perform(get("/site/pins")).andExpect(jsonPath("$", hasSize(0)));
        as(register("Mona", "mona@tools.test"), put("/admin/pins"), "{}").andExpect(status().isForbidden());
    }

    @Test
    void theJoinLinkIsOnlyForStudentsWhoSignedUp() throws Exception {
        String event = event("2099-07-01T20:00", null, false);
        // Cairo is on summer time in July: 20:00 there is 17:00 UTC.
        String page = ok(mvc.perform(get("/events/" + event)).andExpect(jsonPath("$.startsAt").value("2099-07-01T17:00:00Z")).andExpect(jsonPath("$.startsAtCairo").value("2099-07-01T20:00:00")));
        assertThat(page).doesNotContain("meet.example");
        mvc.perform(post("/events/" + event + "/signup")).andExpect(status().isUnauthorized());

        String student = register("Mona", "mona@tools.test");
        as(student, get("/events")).andExpect(jsonPath("$[0].joinUrl").isEmpty()).andExpect(jsonPath("$[0].signedUp").value(false));
        as(student, post("/events/" + event + "/signup")).andExpect(jsonPath("$.joinUrl").value("https://meet.example/room"));
        as(student, post("/events/" + event + "/signup")).andExpect(jsonPath("$.signups").value(1)); // twice is once
        as(admin, get("/admin/events/" + event)).andExpect(jsonPath("$.guests[0].name").value("Mona")).andExpect(jsonPath("$.remindersReady").value(true));
        as(student, delete("/events/" + event + "/signup")).andExpect(jsonPath("$.joinUrl").isEmpty()).andExpect(jsonPath("$.signups").value(0));

        String draft = event("2099-07-02T20:00", null, true);
        mvc.perform(get("/events/" + draft)).andExpect(status().isNotFound());
        as(student, post("/events/" + draft + "/signup")).andExpect(status().isNotFound());
        mvc.perform(get("/events")).andExpect(jsonPath("$", hasSize(1)));
        as(student, post("/events/" + event("2020-01-01T20:00", null, false) + "/signup")).andExpect(status().isConflict());
    }

    @Test
    void theLastSeatGoesToOneStudent() throws Exception {
        String event = event("2099-01-10T20:00", 1, false);
        List<String> students = List.of(register("Mona", "mona@tools.test"), register("Omar", "omar@tools.test"));
        try (var together = Executors.newFixedThreadPool(2)) {
            List<Callable<Integer>> attempts = students.stream().map(student -> (Callable<Integer>) () ->
                    as(student, post("/events/" + event + "/signup")).andReturn().getResponse().getStatus()).toList();
            List<Integer> results = together.invokeAll(attempts).stream().map(Future::resultNow).sorted().toList();
            assertThat(results).containsExactly(200, 409);
        }
    }

    @Test
    void remindersGoOutOnceAndAgainWhenTheEventMoves() throws Exception {
        LocalDateTime soon = LocalDateTime.now(ZoneId.of("Africa/Cairo")).plusMinutes(40).truncatedTo(ChronoUnit.MINUTES);
        String event = event(soon.toString(), null, false);
        String later = event(soon.plusDays(1).toString(), null, false);
        String student = register("Mona", "mona@tools.test");
        for (String id : List.of(event, later)) ok(as(student, post("/events/" + id + "/signup")));

        Object reminders = context.getBean("eventReminders");
        for (int round = 0; round < 2; round++) ReflectionTestUtils.invokeMethod(reminders, "send");
        assertThat(INBOX).hasSize(1);
        MimeMessage mail = INBOX.poll();
        assertThat(mail.getAllRecipients()[0]).hasToString("mona@tools.test");
        assertThat(mail.getSubject()).contains("Live session");
        assertThat(mail.getContent().toString()).contains("https://academy.test.local/events/" + event).contains("بتوقيت القاهرة");

        ok(as(admin, put("/admin/events/" + event), eventJson(soon.plusMinutes(5).toString(), null, false)));
        ReflectionTestUtils.invokeMethod(reminders, "send");
        assertThat(INBOX).hasSize(1);
    }

    @Test
    void theActivityLogNamesWhatChanged() throws Exception {
        String course = course("Java", "0", "ACTIVE");
        ok(as(admin, delete("/admin/courses/" + course)));
        as(admin, delete("/admin/courses/" + course)).andExpect(status().isNotFound()); // failed: not logged
        ok(as(admin, get("/admin/courses")));
        as(admin, get("/admin/activity")).andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].action").value("Deleted a course")).andExpect(jsonPath("$.items[0].item").value("Java"))
                .andExpect(jsonPath("$.items[0].actor").value("admin@tools.test")).andExpect(jsonPath("$.items[1].action").value("Created a course"));
        as(register("Mona", "mona@tools.test"), get("/admin/activity")).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ helpers

    private String course(String title, String price, String status) throws Exception {
        return read(as(admin, post("/admin/courses"), "{\"title\":\"%s\",\"description\":\"d\",\"price\":%s,\"status\":\"%s\"}".formatted(title, price, status)), "$.id");
    }

    private String pay(String student, String course) throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};
        return read(mvc.perform(multipart("/payments").file(new MockMultipartFile("receipt", "r.png", "image/png", png)).param("courseId", course)
                .param("method", "VODAFONE_CASH").param("senderAccount", "01012345678").param("contactPhone", "01112345678")
                .header("Authorization", "Bearer " + student)), "$.id");
    }

    private static String pin(String kind, String id, boolean home, String until) {
        return "{\"kind\":\"%s\",\"targetId\":\"%s\",\"onHome\":%s,\"until\":%s}".formatted(kind, id, home, until == null ? "null" : "\"" + until + "\"");
    }

    private String event(String startsAtCairo, Integer capacity, boolean draft) throws Exception {
        return read(as(admin, post("/admin/events"), eventJson(startsAtCairo, capacity, draft)), "$.event.id");
    }

    private static String eventJson(String startsAtCairo, Integer capacity, boolean draft) {
        return "{\"title\":\"Live session\",\"startsAtCairo\":\"%s\",\"durationMinutes\":60,\"joinUrl\":\"https://meet.example/room\",\"capacity\":%s,\"draft\":%s,\"cancelled\":false}"
                .formatted(startsAtCairo, capacity, draft);
    }
}
