package com.ryan.personal_website_backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Free and paid paths, packages, and what a student has after buying one. */
class PathPricingIntegrationTest extends AdminTestSupport {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};

    String java;    // no price of its own
    String spring;  // 300 alone
    String docker;  // 200 alone
    String soon;    // no price, comes soon
    String student;

    @BeforeEach
    void coursesAndAStudent() throws Exception {
        jdbc.update("DELETE FROM paths");
        java = course("Java", 0, "ACTIVE");
        spring = course("Spring", 300, "ACTIVE");
        docker = course("Docker", 200, "ACTIVE");
        soon = course("Kafka", 0, "COMING_SOON");
        student = register("Mona", "mona@tools.test");
    }

    @Test
    void aFreePathChangesNothing() throws Exception {
        String path = id(save(post("/admin/paths"), "PATH", 0, "ACTIVE", java, spring));
        mvc.perform(get("/paths/" + path)).andExpect(jsonPath("$.kind").value("PATH")).andExpect(jsonPath("$.price").value(0))
                .andExpect(jsonPath("$.forSale").value(false)).andExpect(jsonPath("$.regularPrice").isEmpty())
                .andExpect(jsonPath("$.courses[0].course.free").value(true)).andExpect(jsonPath("$.courses[1].course.free").value(false));
        ok(as(student, post("/enrollments/courses/" + java + "/me")));
        pay(student, "pathId", path).andExpect(status().isBadRequest());
    }

    @Test
    void theCoursesOfAPaidPathArePaidUnlessTheyAreKeptFree() throws Exception {
        String early = register("Early", "early@tools.test");
        ok(as(early, post("/enrollments/courses/" + java + "/me")));

        // Not for a draft, or a path that comes soon: nobody could buy it yet.
        String path = id(save(post("/admin/paths"), "PATH", 400, "DRAFT", java, spring));
        mvc.perform(get("/courses/" + java)).andExpect(jsonPath("$.free").value(true));
        ok(save(put("/admin/paths/" + path), "PATH", 400, "COMING_SOON", java, spring));
        mvc.perform(get("/courses/" + java)).andExpect(jsonPath("$.free").value(true));

        ok(save(put("/admin/paths/" + path), "PATH", 400, "ACTIVE", java, spring));
        mvc.perform(get("/courses/" + java)).andExpect(jsonPath("$.free").value(false)).andExpect(jsonPath("$.price").value(0));
        // Sold only with the path: it can't be joined, and there is no price to pay for it alone.
        as(student, post("/enrollments/courses/" + java + "/me")).andExpect(status().isBadRequest());
        pay(student, "courseId", java).andExpect(status().isBadRequest());
        // Who joined it while it was free keeps it.
        as(early, get("/enrollments/courses/" + java + "/me")).andExpect(jsonPath("$").value(true));
        // There is no "instead of" while one of them has no price of its own.
        mvc.perform(get("/paths/" + path)).andExpect(jsonPath("$.forSale").value(true)).andExpect(jsonPath("$.regularPrice").isEmpty());

        // With its own price it can be bought outside the path too, and that price is a different one.
        ok(price(java, "Java", 250, false));
        mvc.perform(get("/paths/" + path)).andExpect(jsonPath("$.price").value(400)).andExpect(jsonPath("$.regularPrice").value(550));
        ok(pay(student, "courseId", java)).contains("250");

        // Or it stays free, also in the paid path.
        ok(price(java, "Java", 0, true));
        mvc.perform(get("/courses/" + java)).andExpect(jsonPath("$.free").value(true));
        ok(as(student, post("/enrollments/courses/" + java + "/me")));

        // The path is free again: so is the course.
        ok(price(java, "Java", 0, false));
        ok(save(put("/admin/paths/" + path), "PATH", 0, "ACTIVE", java, spring));
        mvc.perform(get("/courses/" + java)).andExpect(jsonPath("$.free").value(true));
    }

    @Test
    void aPaidPathKeepsItsLastVideoLocked() throws Exception {
        ok(as(admin, post("/admin/courses/" + java + "/sections"), "{\"title\":\"S\"}"));
        String section = read(as(admin, get("/admin/courses/" + java + "/curriculum")), "$.sections[0].id");
        ok(as(admin, post("/admin/sections/" + section + "/units"), "{\"title\":\"U\"}"));
        String unit = read(as(admin, get("/admin/courses/" + java + "/curriculum")), "$.sections[0].units[0].id");
        ok(as(admin, post("/admin/units/" + unit + "/lessons/bulk"), "{\"lessons\":[{\"title\":\"One\",\"videoLink\":\"https://x.y/1\"},{\"title\":\"Two\",\"videoLink\":\"https://x.y/2\"}]}"));
        String locked = "$[0].units[0].lessons[1].locked";
        mvc.perform(get("/courses/" + java + "/curriculum")).andExpect(jsonPath(locked).value(false));
        ok(save(post("/admin/paths"), "PATH", 400, "ACTIVE", java, spring));
        mvc.perform(get("/courses/" + java + "/curriculum")).andExpect(jsonPath(locked).value(true)).andExpect(jsonPath("$[0].units[0].lessons[1].videoLink").isEmpty());
    }

    @Test
    void buyingAPathOpensItsCoursesAndTheLaterOnesToo() throws Exception {
        String path = id(save(post("/admin/paths"), "PATH", 400, "ACTIVE", java, spring, soon));
        String payment = id(pay(student, "pathId", path));
        pay(student, "pathId", path).andExpect(status().isConflict());
        assertThatThrownBy(() -> jdbc.update("INSERT INTO payment_requests (id, student_id, student_name, student_email, path_id, course_title, amount, method, sender_account, contact_phone, receipt_key, status) "
                + "SELECT gen_random_uuid(), student_id, student_name, student_email, path_id, course_title, amount, method, sender_account, contact_phone, receipt_key, status FROM payment_requests WHERE id = ?::uuid", payment))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(mine(student)).isEmpty();
        as(admin, get("/admin/payments/" + payment)).andExpect(jsonPath("$.pathId").value(path)).andExpect(jsonPath("$.amount").value(400)).andExpect(jsonPath("$.courseTitle").value("Backend"));

        ok(as(admin, post("/admin/payments/" + payment + "/approve")));
        as(admin, post("/admin/payments/" + payment + "/approve")).andExpect(status().isConflict());
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring");
        as(student, get("/paths/" + path)).andExpect(jsonPath("$.owned").value(true));
        mvc.perform(get("/paths/" + path)).andExpect(jsonPath("$.owned").value(false));
        pay(student, "pathId", path).andExpect(status().isConflict());
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> as(student, get("/news/me")).andExpect(jsonPath("$.items[0].link").value("/paths/" + path + "/checkout")));

        // The day the last one is ready, it opens by itself. A course that joins the path does too.
        ok(as(admin, put("/admin/courses/" + soon), body("Kafka", 0, "ACTIVE", false)));
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring", "Kafka");
        ok(save(put("/admin/paths/" + path), "PATH", 400, "ACTIVE", java, spring, soon, docker));
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring", "Kafka", "Docker");
        // A course that leaves the path stays with those who bought it.
        ok(save(put("/admin/paths/" + path), "PATH", 400, "ACTIVE", java, spring, soon));
        assertThat(mine(student)).contains("Docker");

        // Somebody waits for the rest of it, so it can't be thrown away.
        as(admin, delete("/admin/paths/" + path)).andExpect(status().isConflict());
        as(admin, get("/admin/paths")).andExpect(jsonPath("$[0].owners").value(1));
    }

    @Test
    void aRefundTakesBackOnlyWhatCameWithThePath() throws Exception {
        String alone = id(pay(student, "courseId", spring));
        approve(alone);
        String path = id(save(post("/admin/paths"), "PATH", 400, "ACTIVE", java, spring, docker));
        String second = id(save(post("/admin/paths"), "PATH", 100, "ACTIVE", java, soon));
        String first = id(pay(student, "pathId", path));
        approve(first);
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring", "Docker");
        approve(id(pay(student, "pathId", second)));

        // Java is in the other path too, and Spring was bought alone. Only Docker goes.
        ok(as(admin, post("/admin/payments/" + first + "/refund"), "{}"));
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring");
        as(student, get("/paths/" + path)).andExpect(jsonPath("$.owned").value(false));

        // The other way round: the money for Spring goes back, but it is in a path of the student as well.
        approve(id(pay(student, "pathId", path)));
        ok(as(admin, post("/admin/payments/" + alone + "/refund"), "{}"));
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring", "Docker");
    }

    @Test
    void whoHasEveryCourseIsNotAskedToPayAgain() throws Exception {
        ok(as(student, post("/enrollments/courses/" + java + "/me")));
        approve(id(pay(student, "courseId", spring)));
        String path = id(save(post("/admin/paths"), "PATH", 400, "ACTIVE", java, spring));
        pay(student, "pathId", path).andExpect(status().isConflict());
        // A course that still comes is worth buying.
        ok(save(put("/admin/paths/" + path), "PATH", 400, "ACTIVE", java, spring, soon));
        ok(pay(student, "pathId", path));
    }

    @Test
    void aPathOnHoldIsNotSold() throws Exception {
        String path = id(save(post("/admin/paths"), "PATH", 400, "ON_HOLD", java, spring));
        mvc.perform(get("/paths/" + path)).andExpect(jsonPath("$.forSale").value(false));
        pay(student, "pathId", path).andExpect(status().isBadRequest());
        // Its courses don't become free by that.
        as(student, post("/enrollments/courses/" + java + "/me")).andExpect(status().isBadRequest());
        // Nothing to watch yet: nothing to sell.
        ok(save(put("/admin/paths/" + path), "PATH", 400, "ACTIVE", soon));
        pay(student, "pathId", path).andExpect(status().isBadRequest());
    }

    @Test
    void aPackageCostsLessThanItsCoursesOneByOne() throws Exception {
        for (int price : List.of(0, 500, 600)) save(post("/admin/paths"), "PACKAGE", price, "ACTIVE", spring, docker).andExpect(status().isBadRequest());
        save(post("/admin/paths"), "PACKAGE", 100, "ACTIVE", spring).andExpect(status().isBadRequest());
        ok(save(post("/admin/paths"), "PACKAGE", 0, "DRAFT", spring)); // unfinished
        String id = id(save(post("/admin/paths"), "PACKAGE", 350, "ACTIVE", java, spring, docker));
        mvc.perform(get("/paths/" + id)).andExpect(jsonPath("$.kind").value("PACKAGE")).andExpect(jsonPath("$.price").value(350))
                .andExpect(jsonPath("$.regularPrice").value(500)).andExpect(jsonPath("$.restPrice").value(500)).andExpect(jsonPath("$.forSale").value(true));
        // It is only an offer: a free course in it stays free.
        mvc.perform(get("/courses/" + java)).andExpect(jsonPath("$.free").value(true));

        // Without the course the student has, the rest is cheaper alone; the site can say so.
        approve(id(pay(student, "courseId", spring)));
        as(student, get("/paths/" + id)).andExpect(jsonPath("$.restPrice").value(200));
        approve(id(pay(student, "pathId", id)));
        assertThat(mine(student)).containsExactlyInAnyOrder("Java", "Spring", "Docker");

        // The courses get cheaper later: "instead of" would be a lie, so it is not sold until the admin looks at it.
        ok(price(spring, "Spring", 100, false));
        mvc.perform(get("/paths/" + id)).andExpect(jsonPath("$.forSale").value(false)).andExpect(jsonPath("$.regularPrice").isEmpty());
        pay(register("New", "new@tools.test"), "pathId", id).andExpect(status().isBadRequest());
    }

    @Test
    void aPaymentIsForOneThing() throws Exception {
        pay(student, "note", "nothing").andExpect(status().isBadRequest());
        as(admin, post("/admin/paths"), "{\"title\":\"P\",\"status\":\"DRAFT\",\"price\":-1,\"courseIds\":[]}").andExpect(status().isBadRequest());
        // What an older admin panel sends keeps the price and the kind.
        String path = id(save(post("/admin/paths"), "PACKAGE", 350, "ACTIVE", spring, docker));
        as(admin, put("/admin/paths/" + path), "{\"title\":\"P\",\"status\":\"ACTIVE\",\"courseIds\":[\"" + spring + "\",\"" + docker + "\"]}")
                .andExpect(jsonPath("$.kind").value("PACKAGE")).andExpect(jsonPath("$.price").value(350));
    }

    // ------------------------------------------------------------ helpers

    private String course(String title, int price, String status) throws Exception {
        return id(as(admin, post("/admin/courses"), body(title, price, status, false)));
    }

    private ResultActions price(String course, String title, int price, boolean alwaysFree) throws Exception {
        return as(admin, put("/admin/courses/" + course), body(title, price, "ACTIVE", alwaysFree));
    }

    private static String body(String title, int price, String status, boolean alwaysFree) {
        return "{\"title\":\"" + title + "\",\"description\":\"d\",\"price\":" + price + ",\"status\":\"" + status + "\",\"alwaysFree\":" + alwaysFree + "}";
    }

    private ResultActions save(MockHttpServletRequestBuilder request, String kind, int price, String status, String... courses) throws Exception {
        return as(admin, request, "{\"title\":\"Backend\",\"kind\":\"" + kind + "\",\"price\":" + price + ",\"status\":\"" + status + "\",\"courseIds\":[\"" + String.join("\",\"", courses) + "\"]}");
    }

    private ResultActions pay(String token, String what, String id) throws Exception {
        return mvc.perform(multipart("/payments").file(new MockMultipartFile("receipt", "receipt.png", "image/png", PNG)).param(what, id)
                .param("method", "VODAFONE_CASH").param("senderAccount", "01012345678").param("contactPhone", "01112345678").header("Authorization", "Bearer " + token));
    }

    private void approve(String payment) throws Exception {
        ok(as(admin, post("/admin/payments/" + payment + "/approve")));
    }

    private List<String> mine(String token) throws Exception {
        return read(as(token, get("/enrollments/me")), "$[*].course.title");
    }

    private static String id(ResultActions result) throws Exception {
        return read(result, "$.id");
    }
}
