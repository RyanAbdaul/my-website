package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Paths of courses, the project at the end of each, and the bosses a student has beaten. */
class PathsAndBossesIntegrationTest extends AdminTestSupport {

    String python;
    String databases;
    String student;

    @BeforeEach
    void twoCoursesAndAStudent() throws Exception {
        jdbc.update("DELETE FROM paths");
        python = course("Python", "ACTIVE");
        databases = course("Databases", "ACTIVE");
        student = register("Mona", "mona@tools.test");
    }

    @Test
    void aPathShowsItsCoursesInOrderOnceItIsPublished() throws Exception {
        String hidden = course("Not ready", "DRAFT");
        String id = read(savePath(post("/admin/paths"), "DRAFT", databases, python, hidden), "$.id");
        mvc.perform(get("/paths")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/paths/" + id)).andExpect(status().isNotFound());
        as(student, get("/paths/" + id)).andExpect(status().isNotFound());
        as(admin, get("/paths/" + id)).andExpect(status().isOk());

        // The two change places, and it is published. The draft course stays out of it.
        ok(savePath(put("/admin/paths/" + id), "ACTIVE", python, databases, hidden));
        List<String> titles = read(mvc.perform(get("/paths")), "$[0].courses[*].course.title");
        assertThat(titles).containsExactly("Python", "Databases");
        assertThat((List<String>) read(as(admin, get("/admin/paths")), "$[0].courseIds")).containsExactly(python, databases, hidden);

        // A course in the trash is gone from the path, and comes back to its place.
        ok(as(admin, delete("/admin/courses/" + python)));
        assertThat((List<String>) read(mvc.perform(get("/paths")), "$[0].courses[*].course.title")).containsExactly("Databases");
        ok(as(admin, post("/admin/trash/course/" + python + "/restore")));
        assertThat((List<String>) read(mvc.perform(get("/paths")), "$[0].courses[*].course.title")).containsExactly("Python", "Databases");
        // Gone for good: a hole in the order does no harm.
        jdbc.update("DELETE FROM courses WHERE id = ?::uuid", python);
        assertThat((List<String>) read(mvc.perform(get("/paths")), "$[0].courses[*].course.title")).containsExactly("Databases");
        ok(savePath(put("/admin/paths/" + id), "ACTIVE", databases));
        savePath(put("/admin/paths/" + id), "ACTIVE", python).andExpect(status().isBadRequest());
    }

    @Test
    void aCourseThatComesSoonIsOnThePathButClosed() throws Exception {
        String soon = course("Spring AI", "COMING_SOON");
        end(soon, "kernel-panic");
        String id = read(savePath(post("/admin/paths"), "ACTIVE", python, soon), "$.id");
        mvc.perform(get("/paths/" + id)).andExpect(jsonPath("$.courses.length()").value(2))
                .andExpect(jsonPath("$.courses[1].course.title").value("Spring AI"))
                .andExpect(jsonPath("$.courses[1].course.status").value("COMING_SOON"))
                .andExpect(jsonPath("$.courses[1].hasProject").value(false));

        // Nowhere else: not in the list of courses, and it has no page to open or to join.
        assertThat((List<String>) read(mvc.perform(get("/courses")), "$[*].title")).containsExactlyInAnyOrder("Python", "Databases");
        for (String page : List.of("", "/curriculum", "/project")) as(student, get("/courses/" + soon + page)).andExpect(status().isNotFound());
        as(student, post("/enrollments/courses/" + soon + "/me")).andExpect(status().isNotFound());
        as(admin, get("/courses/" + soon)).andExpect(status().isOk());

        // The day it opens, only its status changes.
        jdbc.update("UPDATE courses SET status = 'ACTIVE' WHERE id = ?::uuid", soon);
        mvc.perform(get("/paths/" + id)).andExpect(jsonPath("$.courses[1].hasProject").value(true));
        join(soon);
    }

    @Test
    void aPausedCourseStaysOpenAndACourseOnHoldTakesNobodyNew() throws Exception {
        join(databases);
        for (String status : List.of("PAUSED", "ON_HOLD", "COMPLETED")) {
            jdbc.update("UPDATE courses SET status = ?, price = 0 WHERE id IN (?::uuid, ?::uuid)", status, python, databases);
            // Visitors still find both, and who has the course goes on learning.
            assertThat((List<String>) read(mvc.perform(get("/courses")), "$[*].status")).containsExactly(status, status);
            as(student, get("/enrollments/courses/" + databases + "/me")).andExpect(jsonPath("$").value(true));
            as(student, get("/courses/" + databases + "/curriculum")).andExpect(status().isOk());

            String newcomer = register("New", status.toLowerCase().replace('_', '-') + "@tools.test");
            as(newcomer, post("/enrollments/courses/" + python + "/me"))
                    .andExpect(status.equals("ON_HOLD") ? status().isBadRequest() : status().is2xxSuccessful());
        }
    }

    @Test
    void visitorsSeeHowAPathIsGoing() throws Exception {
        String id = read(savePath(post("/admin/paths"), "COMING_SOON", python), "$.id");
        // Announced: its card is there, its map isn't.
        mvc.perform(get("/paths")).andExpect(jsonPath("$[0].status").value("COMING_SOON"));
        mvc.perform(get("/paths/" + id)).andExpect(status().isNotFound());
        as(admin, get("/paths/" + id)).andExpect(status().isOk());
        for (String status : List.of("ACTIVE", "PAUSED", "ON_HOLD", "COMPLETED")) {
            ok(savePath(put("/admin/paths/" + id), status, python));
            mvc.perform(get("/paths/" + id)).andExpect(jsonPath("$.status").value(status)).andExpect(jsonPath("$.courses.length()").value(1));
        }
        savePath(put("/admin/paths/" + id), "LATER", python).andExpect(status().isBadRequest());
    }

    @Test
    void pathsCanBeOrderedDeletedAndRestored() throws Exception {
        String first = read(savePath(post("/admin/paths"), "ACTIVE", python), "$.id");
        String second = read(savePath(post("/admin/paths"), "ACTIVE", python, databases), "$.id");
        ok(as(admin, put("/admin/paths/order"), "{\"ids\":[\"" + second + "\",\"" + first + "\"]}"));
        assertThat((List<String>) read(mvc.perform(get("/paths")), "$[*].id")).containsExactly(second, first);
        as(admin, put("/admin/paths/order"), "{\"ids\":[\"" + second + "\"]}").andExpect(status().isBadRequest());
        ok(as(admin, delete("/admin/paths/" + second)));
        assertThat((List<String>) read(mvc.perform(get("/paths")), "$[*].id")).containsExactly(first);
        ok(as(admin, post("/admin/trash/path/" + second + "/restore")));
        assertThat((List<String>) read(mvc.perform(get("/paths")), "$[*].id")).containsExactly(second, first);
    }

    @Test
    void anApprovedProjectBeatsTheBossForGood() throws Exception {
        ok(savePath(post("/admin/paths"), "ACTIVE", python, databases));
        end(python, "outage-dragon");
        join(python);
        String project = read(as(student, get("/courses/" + python + "/project")), "$.id");
        as(student, get("/bosses/me")).andExpect(jsonPath("$[0].boss").value("outage-dragon")).andExpect(jsonPath("$[0].beatenAt").isEmpty());

        // Sent, sent back, sent again, approved.
        String first = read(send(project, "https://github.com/mona/library"), "$.id");
        send(project, "https://github.com/mona/library").andExpect(status().isConflict());
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> as(admin, get("/admin/notifications")).andExpect(jsonPath("$[0].type").value("PROJECT_SUBMITTED")));
        as(admin, get("/admin/today")).andExpect(status().isOk());
        ok(review(first, "NEEDS_WORK"));
        String second = read(send(project, "https://github.com/mona/library2"), "$.id");
        as(admin, get("/admin/project-submissions?status=PENDING")).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].attempt").value(2)).andExpect(jsonPath("$.items[0].studentName").value("Mona"));
        review(second, "APPROVED").andExpect(jsonPath("$.submission.status").value("APPROVED")).andExpect(jsonPath("$.previousAttempts.length()").value(1));
        send(project, "https://github.com/mona/again").andExpect(status().isConflict());

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat((List<String>) read(as(student, get("/news/me")), "$.items[*].kind"))
                .containsExactlyInAnyOrder("PROJECT_APPROVED", "PROJECT_NEEDS_WORK"));
        as(student, get("/news/me")).andExpect(jsonPath("$.items[0].link").value("/courses/" + python + "/boss"));

        // Another boss for the course doesn't change what is in the collection.
        end(python, "kernel-panic");
        as(student, get("/bosses/me")).andExpect(jsonPath("$[0].boss").value("outage-dragon")).andExpect(jsonPath("$[0].beatenAt").isNotEmpty());
        as(student, get("/paths")).andExpect(jsonPath("$[0].courses[0].beatenAt").isNotEmpty()).andExpect(jsonPath("$[0].courses[0].hasProject").value(true))
                .andExpect(jsonPath("$[0].courses[1].hasProject").value(false));
        mvc.perform(get("/paths")).andExpect(jsonPath("$[0].courses[0].beatenAt").isEmpty()).andExpect(jsonPath("$[0].courses[0].boss").value("kernel-panic"));
        as(register("Other", "other@tools.test"), get("/bosses/me")).andExpect(jsonPath("$[0].boss").value("kernel-panic")).andExpect(jsonPath("$[0].beatenAt").isEmpty());

        // The project can't be taken away from those who sent it.
        as(admin, put("/admin/courses/" + python + "/boss"), "{\"boss\":\"kernel-panic\",\"project\":null}").andExpect(status().isConflict());
        as(admin, get("/admin/courses/" + python + "/boss")).andExpect(jsonPath("$.project.title").value("Library"));
    }

    @Test
    void aBossTheSitePickedStaysBeatenToo() throws Exception {
        String title = "x".repeat(250); // with the words around it, longer than the title of a notification may be
        ok(as(admin, put("/admin/courses/" + python + "/boss"), "{\"boss\":null,\"project\":{\"title\":\"" + title + "\",\"instructions\":\"Build it.\"}}"));
        join(python);
        String project = read(as(student, get("/courses/" + python + "/project")), "$.id");
        ok(review(read(send(project, "https://github.com/mona/library"), "$.id"), "APPROVED"));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> as(admin, get("/admin/notifications")).andExpect(jsonPath("$[0].type").value("PROJECT_SUBMITTED")));

        ok(as(admin, put("/admin/courses/" + python + "/boss"), "{\"boss\":\"kernel-panic\",\"project\":{\"title\":\"Library\",\"instructions\":\"Build it.\"}}"));
        as(student, get("/bosses/me")).andExpect(jsonPath("$[0].boss").isEmpty()).andExpect(jsonPath("$[0].beatenAt").isNotEmpty());
        as(student, get("/courses/" + python + "/project")).andExpect(jsonPath("$.boss").isEmpty());
        as(admin, get("/admin/log?kind=LEARNING")).andExpect(jsonPath("$.items[0].action").value("Sent a project for review"));
    }

    @Test
    void onlyThoseWithTheCourseSeeAndSendTheProject() throws Exception {
        mvc.perform(get("/courses/" + python + "/project")).andExpect(status().isNoContent());
        end(python, null);
        mvc.perform(get("/courses/" + python + "/project")).andExpect(jsonPath("$.title").value("Library"))
                .andExpect(jsonPath("$.instructions").isEmpty()).andExpect(jsonPath("$.canSubmit").value(false));
        String project = read(as(student, get("/courses/" + python + "/project")), "$.id");
        send(project, "https://github.com/mona/library").andExpect(status().isForbidden());
        mvc.perform(post("/course-projects/" + project + "/submissions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/bosses/me")).andExpect(status().isUnauthorized());
        for (String path : List.of("/admin/paths", "/admin/project-submissions", "/admin/courses/" + python + "/boss")) as(student, get(path)).andExpect(status().isForbidden());

        join(python);
        as(student, get("/courses/" + python + "/project")).andExpect(jsonPath("$.instructions").value("Build it.")).andExpect(jsonPath("$.canSubmit").value(true));
        for (String link : List.of("", "github.com/mona", "javascript:alert(1)", "ftp://x.y")) send(project, link).andExpect(status().isBadRequest());
        String mine = read(send(project, "https://github.com/mona/library"), "$.id");
        // Even two requests in the same moment can't leave two answers waiting.
        assertThatThrownBy(() -> jdbc.update("INSERT INTO project_submissions (id, project_id, student_id, repo_url, status) "
                + "SELECT gen_random_uuid(), project_id, student_id, 'https://x.y', 'PENDING' FROM project_submissions WHERE id = ?::uuid", mine)).isInstanceOf(DuplicateKeyException.class);
        // Somebody else sees nothing of it.
        assertThat(ok(as(register("Other", "other@tools.test"), get("/courses/" + python + "/project")))).doesNotContain("github.com/mona");
        as(admin, put("/admin/courses/" + databases + "/boss"), "{\"boss\":\"<b>\"}").andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------ helpers

    private String course(String title, String status) throws Exception {
        return read(as(admin, post("/admin/courses"), "{\"title\":\"" + title + "\",\"description\":\"d\",\"price\":100,\"status\":\"" + status + "\"}"), "$.id");
    }

    private ResultActions savePath(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request, String status, String... courses) throws Exception {
        return as(admin, request, "{\"title\":\"Backend\",\"description\":\"From zero\",\"status\":\"" + status + "\",\"courseIds\":[\"" + String.join("\",\"", courses) + "\"]}");
    }

    private void end(String course, String boss) throws Exception {
        ok(as(admin, put("/admin/courses/" + course + "/boss"), "{\"boss\":" + (boss == null ? "null" : "\"" + boss + "\"") + ",\"scene\":\"ocean\",\"project\":{\"title\":\"Library\",\"instructions\":\"Build it.\"}}"));
    }

    private void join(String course) throws Exception {
        String code = JsonPath.read(ok(as(admin, post("/admin/access-codes"), "{\"courseId\":\"" + course + "\",\"maxRedemptions\":1}")), "$.code");
        ok(as(student, post("/access-codes/redeem"), "{\"code\":\"" + code + "\"}"));
    }

    private ResultActions send(String project, String link) throws Exception {
        return as(student, post("/course-projects/" + project + "/submissions"), "{\"repoUrl\":\"" + link + "\",\"liveUrl\":\"\",\"note\":\"Please be kind\"}");
    }

    private ResultActions review(String submission, String status) throws Exception {
        return as(admin, post("/admin/project-submissions/" + submission + "/review"), "{\"status\":\"" + status + "\",\"feedback\":\"Good\"}");
    }
}
