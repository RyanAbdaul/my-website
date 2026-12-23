package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The "Feeds" tab end to end: the admin adds YouTube Shorts, visitors browse and filter them,
 * students comment, the admin moderates. Same properties as {@link ApiIntegrationTest} so both
 * share one Spring context and one PostgreSQL container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
        "app.payments.vodafone-cash.number=01000000000",
        "app.payments.instapay.address=owner@instapay",
        "app.private-upload-dir=target/test-private-uploads",
        "app.upload-dir=target/test-uploads",
        "app.rate-limit.strict.requests=1000",
})
class FeedIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    String admin;

    @BeforeEach
    void signInAdminOnEmptyFeed() throws Exception {
        jdbc.update("DELETE FROM shorts");
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = 'admin@test.local'", Integer.class);
        if (exists == 0) {
            register("Test Admin", "admin@test.local");
            jdbc.update("INSERT INTO user_authorities (user_id, authority) "
                    + "SELECT id, 'ROLE_ADMIN' FROM users WHERE email = 'admin@test.local'");
        }
        admin = token(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.local\",\"password\":\"password123\"}")));
    }

    @Test
    void adminPublishesShortsVisitorsBrowseAndFilterThem() throws Exception {
        String courseId = JsonPath.read(body(as(admin, post("/admin/courses")).content(
                "{\"title\":\"Java in a week\",\"description\":\"d\",\"price\":0,\"status\":\"ACTIVE\"}")), "$.id");

        String first = JsonPath.read(body(as(admin, post("/admin/feeds")).content("""
                {"url":"https://www.youtube.com/shorts/aaaaaaaaaa1","title":"Records in 30s",
                 "tags":["Java","#records"],"courseId":"%s","publishedAt":"2026-01-01T10:00:00Z"}""".formatted(courseId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.youtubeId").value("aaaaaaaaaa1"))
                .andExpect(jsonPath("$.tags[0]").value("java"))
                .andExpect(jsonPath("$.tags[1]").value("records"))
                .andExpect(jsonPath("$.course.title").value("Java in a week"))), "$.id");
        as(admin, post("/admin/feeds")).content("""
                {"url":"youtu.be/bbbbbbbbbb2?si=xyz","title":"Docker tip","tags":["docker"],
                 "publishedAt":"2026-02-01T10:00:00Z"}""").andExpect(status().isCreated());
        as(admin, post("/admin/feeds")).content("""
                {"url":"https://m.youtube.com/watch?v=ccccccccc_3","title":"Spring + Docker",
                 "tags":["docker","spring"],"publishedAt":"2026-03-01T10:00:00Z"}""").andExpect(status().isCreated());

        // Only YouTube links, no duplicates.
        as(admin, post("/admin/feeds")).content("{\"url\":\"https://vimeo.com/12345678901\",\"title\":\"x\"}")
                .andExpect(status().isBadRequest());
        as(admin, post("/admin/feeds")).content("{\"url\":\"https://evil.example/shorts/aaaaaaaaaa1\",\"title\":\"x\"}")
                .andExpect(status().isBadRequest());
        as(admin, post("/admin/feeds")).content("{\"url\":\"https://youtube.com/shorts/aaaaaaaaaa1\",\"title\":\"x\"}")
                .andExpect(status().isConflict());

        // Anonymous visitors: newest first, filter by tags (any of them), tag list, single short.
        String feed = body(mvc.perform(get("/feeds")));
        assertThat((List<String>) JsonPath.read(feed, "$.items[*].title"))
                .containsExactly("Spring + Docker", "Docker tip", "Records in 30s");
        assertThat((List<String>) JsonPath.read(body(mvc.perform(get("/feeds?tag=docker"))), "$.items[*].title"))
                .containsExactly("Spring + Docker", "Docker tip");
        assertThat((List<String>) JsonPath.read(body(mvc.perform(get("/feeds?tag=spring&tag=JAVA"))), "$.items[*].title"))
                .containsExactly("Spring + Docker", "Records in 30s");
        mvc.perform(get("/feeds/tags")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tag").value("docker"))
                .andExpect(jsonPath("$[0].count").value(2));
        mvc.perform(get("/feeds/" + first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.course.id").value(courseId));
        mvc.perform(get("/feeds/00000000-0000-0000-0000-000000000000")).andExpect(status().isNotFound());

        // Edit: retitle, drop the course, change tags.
        as(admin, put("/admin/feeds/" + first)).content("""
                {"url":"https://youtube.com/shorts/aaaaaaaaaa1","title":"Java records","tags":["java"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java records"))
                .andExpect(jsonPath("$.course").doesNotExist())
                .andExpect(jsonPath("$.tags.length()").value(1));

        // Deleting the related course keeps the short but unlinks it.
        as(admin, put("/admin/feeds/" + first)).content("""
                {"url":"https://youtube.com/shorts/aaaaaaaaaa1","title":"Java records","tags":["java"],"courseId":"%s"}"""
                .formatted(courseId)).andExpect(status().isOk());
        jdbc.update("DELETE FROM courses WHERE id = ?::uuid", courseId);
        as(admin, get("/admin/feeds/" + first)).andExpect(jsonPath("$.course").doesNotExist());

        // Visitors then get the open course that fits the tags; without one there is no link.
        mvc.perform(get("/feeds/" + first)).andExpect(jsonPath("$.course.title").value("Java for Beginners"));
        assertThat((List<String>) JsonPath.read(body(mvc.perform(get("/feeds?tag=java"))), "$.items[*].course.title"))
                .containsExactly("Java for Beginners");
        assertThat((List<Object>) JsonPath.read(body(mvc.perform(get("/feeds"))), "$.items[?(@.title=='Docker tip')].course"))
                .containsOnlyNulls();

        as(admin, delete("/admin/feeds/" + first)).andExpect(status().isNoContent());
        mvc.perform(get("/feeds/" + first)).andExpect(status().isNotFound());
    }

    @Test
    void studentsCommentAndTheAdminModerates() throws Exception {
        String shortId = JsonPath.read(body(as(admin, post("/admin/feeds")).content(
                "{\"url\":\"https://youtube.com/shorts/ddddddddd_4\",\"title\":\"Git tip\",\"tags\":[\"git\"]}")), "$.id");
        String student = register("Sara Hassan", "sara.feed@test.local");

        // Anonymous visitors may read but not write.
        mvc.perform(post("/feeds/" + shortId + "/comments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\":\"hi\"}")).andExpect(status().isUnauthorized());
        as(student, post("/feeds/" + shortId + "/comments")).content("{\"body\":\"   \"}")
                .andExpect(status().isBadRequest());

        String commentId = JsonPath.read(body(as(student, post("/feeds/" + shortId + "/comments"))
                .content("{\"body\":\"  Super useful!  \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("Sara Hassan"))
                .andExpect(jsonPath("$.body").value("Super useful!"))), "$.id");
        as(student, post("/feeds/" + shortId + "/comments")).content("{\"body\":\"Second\"}")
                .andExpect(status().isCreated());

        mvc.perform(get("/feeds/" + shortId + "/comments")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].body").value("Second"))
                .andExpect(jsonPath("$.items[0].authorEmail").doesNotExist());
        mvc.perform(get("/feeds/" + shortId)).andExpect(jsonPath("$.commentCount").value(2));

        // Students cannot reach the admin endpoints.
        as(student, get("/admin/feeds")).andExpect(status().isForbidden());
        as(student, post("/admin/feeds")).content("{\"url\":\"https://youtu.be/eeeeeeeeee5\",\"title\":\"x\"}")
                .andExpect(status().isForbidden());
        as(student, delete("/admin/feeds/comments/" + commentId)).andExpect(status().isForbidden());

        as(admin, get("/admin/feeds/" + shortId + "/comments"))
                .andExpect(jsonPath("$.items[1].authorEmail").value("sara.feed@test.local"));
        as(admin, delete("/admin/feeds/comments/" + commentId)).andExpect(status().isNoContent());
        as(admin, delete("/admin/feeds/comments/" + commentId)).andExpect(status().isNotFound());
        mvc.perform(get("/feeds/" + shortId + "/comments")).andExpect(jsonPath("$.totalItems").value(1));

        // Deleting the short hides its comments; an undo brings them back with it.
        as(admin, delete("/admin/feeds/" + shortId)).andExpect(status().isNoContent());
        mvc.perform(get("/feeds/" + shortId + "/comments")).andExpect(status().isNotFound());
        as(admin, post("/admin/trash/short/" + shortId + "/restore")).andExpect(status().isNoContent());
        mvc.perform(get("/feeds/" + shortId + "/comments")).andExpect(jsonPath("$.totalItems").value(1));
    }

    // ------------------------------------------------------------ helpers

    private String register(String name, String email) throws Exception {
        return token(mvc.perform(post("/auth/students").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"password123\"}")));
    }

    private Request as(String token, MockHttpServletRequestBuilder builder) {
        return new Request(mvc, builder.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON));
    }

    private static String token(ResultActions result) throws Exception {
        return JsonPath.read(body(result.andExpect(status().is2xxSuccessful())), "$.token");
    }

    private static String body(ResultActions result) throws Exception {
        return result.andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
    }

    private static String body(Request request) throws Exception {
        return body(request.run());
    }

    record Request(MockMvc mvc, MockHttpServletRequestBuilder builder) {
        Request content(String json) {
            return new Request(mvc, builder.content(json));
        }

        ResultActions andExpect(org.springframework.test.web.servlet.ResultMatcher matcher) throws Exception {
            return run().andExpect(matcher);
        }

        ResultActions run() throws Exception {
            return mvc.perform(builder);
        }
    }
}
