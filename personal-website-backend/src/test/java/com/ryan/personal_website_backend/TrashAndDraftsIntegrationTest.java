package com.ryan.personal_website_backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Deleting can be undone, and nothing unfinished or deleted ever reaches a student. */
class TrashAndDraftsIntegrationTest extends AdminTestSupport {

    String course;
    String section;
    String unit;
    String student;

    @BeforeEach
    void courseWithTwoVideos() throws Exception {
        course = read(as(admin, post("/admin/courses"), "{\"title\":\"SQL\",\"description\":\"d\",\"price\":0,\"status\":\"ACTIVE\"}"), "$.id");
        section = read(as(admin, post("/admin/courses/" + course + "/sections"), "{\"title\":\"Basics\"}"), "$.sections[0].id");
        unit = read(as(admin, post("/admin/sections/" + section + "/units"), "{\"title\":\"Unit\"}"), "$.sections[0].units[0].id");
        ok(as(admin, post("/admin/units/" + unit + "/lessons/bulk"), "{\"lessons\":[{\"title\":\"One\"},{\"title\":\"Two\"}]}"));
        student = register("Mona", "mona@tools.test");
        ok(as(student, post("/enrollments/courses/" + course + "/me")));
    }

    @Test
    void theTotalTimeShowsOnlyWhenEveryLengthIsKnown() throws Exception {
        String one = lesson("One");
        String two = lesson("Two");
        for (String id : List.of(one, two)) ok(as(admin, put("/admin/lessons/" + id), "{\"title\":\"L\",\"videoLink\":\"https://youtu.be/Li7kx3BPn5M\"}"));
        String lengths = "/admin/courses/" + course + "/lesson-lengths";
        ok(as(admin, put(lengths), "{\"minutes\":{\"" + one + "\":4}}"));
        mvc.perform(get("/courses/" + course)).andExpect(jsonPath("$.totalMinutes").value(0)); // not 4: one is missing
        as(admin, put(lengths), "{\"minutes\":{\"" + two + "\":17}}").andExpect(jsonPath("$.sections[0].units[0].lessons[*].durationMinutes").value(org.hamcrest.Matchers.contains(4, 17)));
        mvc.perform(get("/courses/" + course)).andExpect(jsonPath("$.totalMinutes").value(21));

        as(admin, put(lengths), "{\"minutes\":{\"" + two + "\":0}}").andExpect(status().isBadRequest());
        as(student, put(lengths), "{\"minutes\":{\"" + two + "\":1}}").andExpect(status().isForbidden());
        ok(as(admin, put("/admin/lessons/" + two), "{\"title\":\"No video yet\"}")); // nothing to measure, so nothing is missing
        mvc.perform(get("/courses/" + course)).andExpect(jsonPath("$.totalMinutes").value(4));
    }

    @Test
    void aDeletedCourseComesBackWithItsStudentsAndProgress() throws Exception {
        String one = lesson("One");
        ok(as(student, put("/progress/lesson/" + one + "/me"), "{\"isComplete\":true}"));
        ok(as(student, put("/progress/course/" + course + "/last-lesson"), "{\"lessonId\":\"" + one + "\"}"));
        ok(as(admin, post("/admin/access-codes"), "{\"courseId\":\"" + course + "\",\"code\":\"GIFT-SQL\"}"));

        ok(as(admin, delete("/admin/courses/" + course)));
        mvc.perform(get("/courses/" + course)).andExpect(status().isNotFound());
        mvc.perform(get("/courses/" + course + "/curriculum")).andExpect(status().isNotFound());
        as(student, get("/lessons/" + one + "/extras")).andExpect(status().isNotFound());
        as(student, get("/enrollments/me")).andExpect(jsonPath("$", hasSize(0)));
        as(admin, get("/admin/access-codes")).andExpect(jsonPath("$", hasSize(0)));
        as(student, post("/access-codes/redeem"), "{\"code\":\"GIFT-SQL\"}").andExpect(status().isBadRequest());
        as(admin, get("/admin/dashboard")).andExpect(jsonPath("$.enrollments").value(0));

        restore("course", course);
        as(student, get("/enrollments/me")).andExpect(jsonPath("$[0].completedLessons").value(1)).andExpect(jsonPath("$[0].lastLessonId").value(one));
        as(admin, get("/admin/trash")).andExpect(jsonPath("$.items", hasSize(0))).andExpect(jsonPath("$.keptForDays").value(30));
    }

    @Test
    void aSectionReturnsWithEverythingThatLeftWithItAndNothingElse() throws Exception {
        String one = lesson("One");
        ok(as(admin, delete("/admin/lessons/" + one)));
        ok(as(admin, delete("/admin/sections/" + section)));
        ok(as(admin, post("/admin/courses/" + course + "/sections"), "{\"title\":\"New section\"}"));

        // The unit and "Two" went with the section, so they aren't listed separately.
        List<String> kinds = read(as(admin, get("/admin/trash")), "$.items[*].kind");
        assertThat(kinds).containsExactly("section", "lesson");
        as(admin, post("/admin/trash/lesson/" + one + "/restore")).andExpect(status().isConflict());

        restore("section", section);
        String outline = ok(mvc.perform(get("/courses/" + course + "/curriculum")));
        assertThat((List<String>) com.jayway.jsonpath.JsonPath.read(outline, "$[*].title")).containsExactly("Basics", "New section");
        assertThat((List<String>) com.jayway.jsonpath.JsonPath.read(outline, "$[0].units[0].lessons[*].title")).containsExactly("Two");

        restore("lesson", one);
        // Back in first place, and the positions stay 1, 2 without a gap.
        assertThat(this.<List<String>>titles()).containsExactly("One", "Two");
        assertThat(AdminTestSupport.<List<Integer>>read(mvc.perform(get("/courses/" + course + "/curriculum")), "$[0].units[0].lessons[*].orderIndex")).containsExactly(1, 2);
        as(admin, post("/admin/trash/lesson/" + one + "/restore")).andExpect(status().isNotFound());
    }

    @Test
    void progressIgnoresDeletedAndDraftVideos() throws Exception {
        String one = lesson("One");
        String two = lesson("Two");
        for (String id : List.of(one, two)) ok(as(student, put("/progress/lesson/" + id + "/me"), "{\"isComplete\":true}"));
        ok(as(admin, delete("/admin/lessons/" + one)));
        as(student, get("/enrollments/me")).andExpect(jsonPath("$[0].completedLessons").value(1)).andExpect(jsonPath("$[0].course.lessonCount").value(1));
        ok(as(admin, put("/admin/lessons/" + two), "{\"title\":\"Two\",\"draft\":true}"));
        as(student, get("/enrollments/me")).andExpect(jsonPath("$[0].completedLessons").value(0)).andExpect(jsonPath("$[0].course.lessonCount").value(0));
        restore("lesson", one);
        as(student, get("/progress/course/" + course + "/me")).andExpect(jsonPath("$.completedLessonIds", hasSize(1)));
    }

    @Test
    void draftVideosAreOnlyForTheAdmin() throws Exception {
        ok(as(admin, post("/admin/units/" + unit + "/lessons"), "{\"title\":\"Secret\",\"draft\":true}"));
        String secret = lesson("Secret");
        assertThat(this.<List<String>>titles()).containsExactly("One", "Two");
        as(student, get("/lessons/" + secret + "/extras")).andExpect(status().isNotFound());
        as(student, put("/progress/lesson/" + secret + "/me"), "{\"isComplete\":true}").andExpect(status().isNotFound());

        // Editing without mentioning the draft keeps it one; publishing is explicit.
        ok(as(admin, put("/admin/lessons/" + secret), "{\"title\":\"Still secret\"}"));
        assertThat(this.<List<String>>titles()).containsExactly("One", "Two");
        ok(as(admin, put("/admin/lessons/" + secret), "{\"title\":\"Public\",\"draft\":false}"));
        assertThat(this.<List<String>>titles()).containsExactly("One", "Two", "Public");
    }

    @Test
    void anArticleIsAnnouncedOnlyWhenItIsPublished() throws Exception {
        String id = read(as(admin, post("/admin/articles"), """
                {"title":"What I'd change","content":"Text","videoUrl":"https://youtu.be/abcdefghijk","courseId":"%s","draft":true}""".formatted(course)), "$.id");
        mvc.perform(get("/articles/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/articles")).andExpect(jsonPath("$", hasSize(0)));
        as(admin, get("/articles/" + id)).andExpect(jsonPath("$.draft").value(true));
        as(admin, get("/admin/articles")).andExpect(jsonPath("$", hasSize(1)));
        as(admin, post("/linkedin/articles/" + id + "/publish")).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM linkedin_publications", Integer.class)).isZero();

        ok(as(admin, put("/admin/articles/" + id), """
                {"title":"What I'd change","content":"Text","videoUrl":"https://youtu.be/abcdefghijk","courseId":"%s","draft":false}""".formatted(course)));
        mvc.perform(get("/articles?video=true")).andExpect(jsonPath("$[0].youtubeId").value("abcdefghijk")).andExpect(jsonPath("$[0].courseTitle").value("SQL"));
        mvc.perform(get("/articles?video=false")).andExpect(jsonPath("$", hasSize(0)));
        org.awaitility.Awaitility.await().untilAsserted(() ->
                assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM linkedin_publications", Integer.class)).isEqualTo(1));

        ok(as(admin, delete("/admin/articles/" + id)));
        mvc.perform(get("/articles/" + id)).andExpect(status().isNotFound());
        restore("article", id);
        mvc.perform(get("/articles/" + id)).andExpect(status().isOk());
    }

    @Test
    void aShortCanBeAddedAgainWhileTheOldOneIsInTheTrash() throws Exception {
        String body = "{\"url\":\"https://youtube.com/shorts/aaaaaaaaaa1\",\"title\":\"Tip\",\"tags\":[\"sql\"],\"draft\":%s}";
        String old = read(as(admin, post("/admin/feeds"), body.formatted(true)), "$.id");
        mvc.perform(get("/feeds")).andExpect(jsonPath("$.items", hasSize(0)));
        mvc.perform(get("/feeds/tags")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/feeds/" + old)).andExpect(status().isNotFound());
        as(student, post("/feeds/" + old + "/comments"), "{\"body\":\"hi\"}").andExpect(status().isNotFound());
        ok(as(admin, delete("/admin/feeds/" + old)));

        String again = read(as(admin, post("/admin/feeds"), body.formatted(false)), "$.id");
        as(admin, post("/admin/trash/short/" + old + "/restore")).andExpect(status().isConflict());
        ok(as(admin, delete("/admin/feeds/" + again)));
        restore("short", old);
    }

    @Test
    void codeForADeletedVideoWaitsInTheTrashToo() throws Exception {
        String one = lesson("One");
        String assignment = read(as(admin, post("/admin/lessons/" + one + "/assignments"), "{\"title\":\"Task\",\"instructions\":\"Do\",\"language\":\"sql\"}"), "$.assignments[0].id");
        String submission = read(as(student, post("/assignments/" + assignment + "/submissions"), "{\"code\":\"SELECT 1\"}"), "$.id");
        ok(as(admin, delete("/admin/lessons/" + one)));
        as(admin, get("/admin/submissions")).andExpect(jsonPath("$.totalItems").value(0));
        as(admin, get("/admin/submissions/" + submission)).andExpect(status().isNotFound());
        as(admin, get("/admin/dashboard")).andExpect(jsonPath("$.pendingSubmissions").value(0));
        as(student, get("/assignments/me")).andExpect(jsonPath("$", hasSize(0)));
        as(student, post("/assignments/" + assignment + "/submissions"), "{\"code\":\"x\"}").andExpect(status().isNotFound());
        restore("lesson", one);
        as(admin, get("/admin/submissions?status=PENDING")).andExpect(jsonPath("$.totalItems").value(1));
    }

    @Autowired
    org.springframework.context.ApplicationContext context;

    @Test
    void theTrashIsEmptiedAfterThirtyDays() throws Exception {
        String article = read(as(admin, post("/admin/articles"), "{\"title\":\"Old\",\"content\":\"x\",\"tags\":[\"java\"]}"), "$.id");
        ok(as(admin, delete("/admin/articles/" + article)));
        ok(as(admin, delete("/admin/courses/" + course)));
        jdbc.update("UPDATE articles SET deleted_at = now() - interval '31 days'");
        Object service = context.getBean("trashService");
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(service, "emptyOldItems");
        List<String> kinds = read(as(admin, get("/admin/trash")), "$.items[*].kind");
        assertThat(kinds).containsExactly("course");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM articles", Integer.class)).isZero();
    }

    private void restore(String kind, String id) throws Exception {
        as(admin, post("/admin/trash/" + kind + "/" + id + "/restore")).andExpect(status().isNoContent());
    }

    private <T> T titles() throws Exception {
        return read(mvc.perform(get("/courses/" + course + "/curriculum")), "$[*].units[*].lessons[*].title");
    }

    private String lesson(String title) throws Exception {
        List<String> ids = read(as(admin, get("/admin/courses/" + course + "/curriculum")), "$.sections[*].units[*].lessons[?(@.title=='" + title + "')].id");
        return ids.getFirst();
    }
}
