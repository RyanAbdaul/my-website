package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What a student hears about reviews and payments, the certificate at the end of a course, and the weekly goal. */
class StudentNewsIntegrationTest extends AdminTestSupport {

    private static final byte[] PNG = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

    @Autowired
    ApplicationContext context;

    String course;
    String first;
    String second;
    String student;

    @BeforeEach
    void aCourseAndAStudent() throws Exception {
        course = read(as(admin, post("/admin/courses"), "{\"title\":\"Python\",\"description\":\"d\",\"price\":100,\"status\":\"ACTIVE\",\"freeLessons\":0}"), "$.id");
        String section = read(as(admin, post("/admin/courses/" + course + "/sections"), "{\"title\":\"Basics\"}"), "$.sections[0].id");
        String unit = read(as(admin, post("/admin/sections/" + section + "/units"), "{\"title\":\"U1\"}"), "$.sections[0].units[0].id");
        first = read(as(admin, post("/admin/units/" + unit + "/lessons"), "{\"title\":\"Functions\"}"), "$.sections[0].units[0].lessons[0].id");
        second = read(as(admin, post("/admin/units/" + unit + "/lessons"), "{\"title\":\"Loops\"}"), "$.sections[0].units[0].lessons[1].id");
        student = register("Mona", "mona@tools.test");
    }

    @Test
    void severalReviewsBecomeOneEmailAndTheBellCountsThem() throws Exception {
        join();
        review(submit(assignment("[Hard] Double"), "a"), "APPROVED");
        String triple = submit(assignment("Triple"), "b");
        review(triple, "NEEDS_WORK");
        review(triple, "NEEDS_WORK"); // only the feedback changed
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> as(student, get("/news/me")).andExpect(jsonPath("$.unread").value(2)));
        Thread.sleep(300);
        List<String> kinds = read(as(student, get("/news/me")), "$.items[*].kind");
        assertThat(kinds).containsExactlyInAnyOrder("ANSWER_NEEDS_WORK", "ANSWER_APPROVED");

        sendEmails();
        assertThat(INBOX).as("more reviews may follow").isEmpty();
        jdbc.update("UPDATE student_news SET mail_after = now() - interval '1 second'");
        sendEmails();
        sendEmails();
        assertThat(INBOX).hasSize(1);
        var mail = INBOX.peek();
        assertThat(mail.getAllRecipients()).extracting(Object::toString).containsExactly("mona@tools.test");
        assertThat(mail.getSubject()).endsWith("(+1)").doesNotContain("[Hard]");
        assertThat((String) mail.getContent()).contains("\"Double\" was approved", "\"Triple\" needs", "اتقبلت", "https://academy.test.local/assignments/class/" + first);
    }

    @Test
    void whatWasSeenOnTheSiteIsNotMailed() throws Exception {
        join();
        review(submit(assignment("Double"), "a"), "APPROVED");
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> as(student, get("/news/me")).andExpect(jsonPath("$.unread").value(1)));
        as(student, post("/news/me/read")).andExpect(status().isNoContent());
        as(student, get("/news/me")).andExpect(jsonPath("$.unread").value(0)).andExpect(jsonPath("$.items[0].read").value(true));
        jdbc.update("UPDATE student_news SET mail_after = now() - interval '1 second'");
        sendEmails();
        assertThat(INBOX).isEmpty();
        as(register("Other", "other@tools.test"), get("/news/me")).andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get("/news/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void anAcceptedPaymentIsAnnounced() throws Exception {
        String payment = JsonPath.read(ok(mvc.perform(multipart("/payments").file(new MockMultipartFile("receipt", "r.png", "image/png", PNG))
                .param("courseId", course).param("method", "VODAFONE_CASH").param("senderAccount", "01012345678").param("contactPhone", "01012345678")
                .header("Authorization", "Bearer " + student))), "$.id");
        ok(as(admin, post("/admin/payments/" + payment + "/approve"), "{}"));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> as(student, get("/news/me"))
                .andExpect(jsonPath("$.items[0].kind").value("PAYMENT_APPROVED")).andExpect(jsonPath("$.items[0].link").value("/courses/" + course + "/checkout")));
    }

    @Test
    void theCertificateNeedsEveryVideoAndIsPublic() throws Exception {
        as(student, post("/progress/course/" + course + "/certificate")).andExpect(status().isForbidden());
        join();
        done(first, true);
        as(student, post("/progress/course/" + course + "/certificate")).andExpect(status().isConflict());
        done(second, true);
        String id = read(as(student, post("/progress/course/" + course + "/certificate")), "$.id");
        assertThat((String) read(as(student, post("/progress/course/" + course + "/certificate")), "$.id")).isEqualTo(id);
        String page = ok(mvc.perform(get("/course-certificates/" + id)));
        assertThat(page).contains("Mona", "Python").doesNotContain("@tools.test");
        assertThat((Integer) JsonPath.read(page, "$.lessonCount")).isEqualTo(2);
        mvc.perform(get("/course-certificates/" + course)).andExpect(status().isNotFound());
    }

    @Test
    void theWeekCountsVideosAndAnswers() throws Exception {
        join();
        done(first, true);
        done(first, true);
        done(second, true);
        submit(assignment("Double"), "a");
        jdbc.update("UPDATE progress SET completed_at = now() - interval '8 days' WHERE lesson_id = ?::uuid", second);
        as(student, get("/learning/week")).andExpect(jsonPath("$.goal").value(5)).andExpect(jsonPath("$.videos").value(1))
                .andExpect(jsonPath("$.answers").value(1)).andExpect(jsonPath("$.total").value(3));
        done(first, false);
        as(student, put("/learning/week"), "{\"goal\":3}").andExpect(jsonPath("$.goal").value(3)).andExpect(jsonPath("$.videos").value(0));
        as(student, put("/learning/week"), "{\"goal\":0}").andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ helpers

    private void sendEmails() {
        ReflectionTestUtils.invokeMethod(context.getBean("studentNews"), "sendEmails");
    }

    private void join() throws Exception {
        String code = read(as(admin, post("/admin/access-codes"), "{\"courseId\":\"" + course + "\",\"maxRedemptions\":1}"), "$.code");
        ok(as(student, post("/access-codes/redeem"), "{\"code\":\"" + code + "\"}"));
    }

    private void done(String lesson, boolean complete) throws Exception {
        ok(as(student, put("/progress/lesson/" + lesson + "/me"), "{\"isComplete\":" + complete + "}"));
    }

    private String assignment(String title) throws Exception {
        ok(as(admin, post("/admin/lessons/" + first + "/assignments"), "{\"title\":\"" + title + "\",\"instructions\":\"i\",\"language\":\"python\"}"));
        return jdbc.queryForObject("SELECT id::text FROM assignments WHERE title = ? AND lesson_id = ?::uuid", String.class, title, first);
    }

    private String submit(String assignment, String code) throws Exception {
        return read(as(student, post("/assignments/" + assignment + "/submissions"), "{\"code\":\"" + code + "\"}"), "$.id");
    }

    private void review(String submission, String status) throws Exception {
        ok(as(admin, post("/admin/submissions/" + submission + "/review"), "{\"status\":\"" + status + "\",\"feedback\":\"f\"}"));
    }
}
