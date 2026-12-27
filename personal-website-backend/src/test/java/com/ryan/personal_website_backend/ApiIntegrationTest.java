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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end through HTTP + security + JPA + Flyway on a real PostgreSQL:
 * building a course, buying it with a manual payment, access codes, and the security rules.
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
class ApiIntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    String admin;

    /** The migrations seed the real owner account, so the tests promote their own admin. */
    @BeforeEach
    void signInAdmin() throws Exception {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = 'admin@test.local'", Integer.class);
        if (exists == 0) {
            register("Test Admin", "admin@test.local");
            jdbc.update("INSERT INTO user_authorities (user_id, authority) "
                    + "SELECT id, 'ROLE_ADMIN' FROM users WHERE email = 'admin@test.local'");
            // Not the first time from here, so signing in raises no alert.
            jdbc.update("INSERT INTO site_log (id, happened_at, kind, action, actor, address) VALUES (gen_random_uuid(), now() - interval '1 day', 'SIGN_IN', 'Signed in', 'admin@test.local', '127.0.0.1')");
        }
        admin = token(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.local\",\"password\":\"password123\"}")));
    }

    @Test
    void buildCourseThenBuyItWithVodafoneCash() throws Exception {
        String courseId = createCourse("Spring Boot from zero", "750");

        // Admin builds the outline: section → unit → lessons, with bulk add and moves.
        String curriculum = body(as(admin, post("/admin/courses/" + courseId + "/sections"))
                .content("{\"title\":\"Basics\"}"));
        String sectionId = JsonPath.read(curriculum, "$.sections[0].id");
        curriculum = body(as(admin, post("/admin/sections/" + sectionId + "/units")).content("{\"title\":\"Unit 1\"}"));
        String unit1 = JsonPath.read(curriculum, "$.sections[0].units[0].id");
        curriculum = body(as(admin, post("/admin/sections/" + sectionId + "/units")).content("{\"title\":\"Unit 2\"}"));
        String unit2 = JsonPath.read(curriculum, "$.sections[0].units[1].id");

        curriculum = body(as(admin, post("/admin/units/" + unit1 + "/lessons/bulk")).content("""
                {"lessons":[
                  {"title":"Intro","videoLink":"https://video.example/1","freePreview":true},
                  {"title":"Setup","videoLink":"https://video.example/2"},
                  {"title":"Hello world","videoLink":"https://video.example/3"}]}"""));
        List<String> titles = JsonPath.read(curriculum, "$.sections[0].units[0].lessons[*].title");
        assertThat(titles).containsExactly("Intro", "Setup", "Hello world");

        // Move "Hello world" to the top of Unit 2; Unit 1 closes the gap.
        String helloId = JsonPath.read(curriculum, "$.sections[0].units[0].lessons[2].id");
        curriculum = body(as(admin, put("/admin/lessons/" + helloId + "/move"))
                .content("{\"targetId\":\"" + unit2 + "\",\"position\":1}"));
        assertThat((List<String>) JsonPath.read(curriculum, "$.sections[0].units[1].lessons[*].title"))
                .containsExactly("Hello world");
        assertThat((List<Integer>) JsonPath.read(curriculum, "$.sections[0].units[0].lessons[*].orderIndex"))
                .containsExactly(1, 2);

        // Anonymous visitors see the outline, but only the free preview's video.
        String outline = body(mvc.perform(get("/courses/" + courseId + "/curriculum")));
        assertThat((List<Object>) JsonPath.read(outline, "$[0].units[0].lessons[*].videoLink"))
                .containsExactly("https://video.example/1", null);

        // A student signs up and pays.
        String student = register("Mona Ali", "mona@test.local");
        mvc.perform(get("/payments/methods")).andExpect(status().isOk())
                .andExpect(jsonPath("$.methods.length()").value(2));
        String paymentId = JsonPath.read(body(submitPayment(student, courseId).andExpect(status().isCreated())), "$.id");
        submitPayment(student, courseId).andExpect(status().isConflict());

        // The admin is notified and sees the refund details.
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                as(admin, get("/admin/notifications/unread-count")).andExpect(jsonPath("$.unread").value(1)));
        as(admin, get("/admin/payments?status=PENDING&q=mona"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].senderAccount").value("01012345678"))
                .andExpect(jsonPath("$.items[0].contactPhone").value("01112345678"))
                .andExpect(jsonPath("$.items[0].amount").value(750.0));
        as(admin, get("/admin/payments/" + paymentId + "/receipt")).andExpect(status().isOk());

        // Not yet approved → no access.
        as(student, get("/enrollments/courses/" + courseId + "/me")).andExpect(jsonPath("$").value(false));

        as(admin, post("/admin/payments/" + paymentId + "/approve")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        as(student, get("/enrollments/courses/" + courseId + "/me")).andExpect(jsonPath("$").value(true));
        outline = body(as(student, get("/courses/" + courseId + "/curriculum")));
        assertThat((List<Object>) JsonPath.read(outline, "$[0].units[0].lessons[*].videoLink"))
                .containsExactly("https://video.example/1", "https://video.example/2");

        // Progress and reviews only for the student themself.
        String setupId = JsonPath.read(outline, "$[0].units[0].lessons[1].id");
        as(student, put("/progress/lesson/" + setupId + "/me")).content("{\"isComplete\":true}")
                .andExpect(jsonPath("$.completedLessonIds[0]").value(setupId));
        as(student, post("/reviews")).content("{\"courseId\":\"" + courseId + "\",\"rating\":5,\"comment\":\"Great\"}")
                .andExpect(status().isCreated());
        as(student, get("/enrollments/me")).andExpect(jsonPath("$[0].completedLessons").value(1));

        // Refunding an approved payment takes access away again.
        as(admin, post("/admin/payments/" + paymentId + "/refund")).content("{\"reference\":\"VF-123\"}")
                .andExpect(jsonPath("$.status").value("REFUNDED"));
        as(student, get("/enrollments/courses/" + courseId + "/me")).andExpect(jsonPath("$").value(false));

        // Deleting a course with enrollments, progress and reviews works (database cascades).
        as(admin, delete("/admin/courses/" + courseId)).andExpect(status().isNoContent());
        mvc.perform(get("/courses/" + courseId)).andExpect(status().isNotFound());
    }

    @Test
    void accessCodesAndAdminGrantsUnlockCourses() throws Exception {
        String courseA = createCourse("Course A", "300");
        String courseB = createCourse("Course B", "300");
        String student = register("Omar Hassan", "omar@test.local");

        String code = JsonPath.read(body(as(admin, post("/admin/access-codes"))
                .content("{\"courseId\":\"" + courseA + "\",\"maxRedemptions\":1}")), "$.code");
        as(student, post("/access-codes/redeem")).content("{\"code\":\"" + code.toLowerCase() + "\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.courseTitle").value("Course A"));
        String other = register("Sara Adel", "sara@test.local");
        as(other, post("/access-codes/redeem")).content("{\"code\":\"" + code + "\"}")
                .andExpect(status().isBadRequest());

        String studentId = JsonPath.read(body(as(admin, get("/admin/students?q=omar"))), "$.items[0].id");
        as(admin, post("/admin/students/" + studentId + "/courses")).content("{\"courseId\":\"" + courseB + "\"}")
                .andExpect(jsonPath("$.enrollments.length()").value(2));
        as(admin, delete("/admin/students/" + studentId + "/courses/" + courseB))
                .andExpect(jsonPath("$.enrollments.length()").value(1));

        as(admin, delete("/admin/students/" + studentId)).andExpect(status().isNoContent());
        as(admin, get("/admin/students?q=omar")).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void adminUploadsImagesAndEditsTheHomePageHero() throws Exception {
        String url = JsonPath.read(body(mvc.perform(multipart("/admin/uploads/images")
                .file(new MockMultipartFile("file", "character.png", "image/png", PNG))
                .param("folder", "site")
                .header("Authorization", "Bearer " + admin))), "$.url");
        assertThat(url).startsWith("/api/uploads/site/").endsWith(".png");
        // Its name is never used again, so browsers may keep it.
        mvc.perform(get(url.substring("/api".length()))).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"));

        mvc.perform(get("/site/hero")).andExpect(status().isOk())
                .andExpect(jsonPath("$.character.width").value(100.0))
                .andExpect(jsonPath("$.swordVisible").value(true));

        String hero = """
                {"character":{"imageUrl":"%s","x":40,"y":55,"width":90,"rotation":0},
                 "sword":{"imageUrl":"","x":60,"y":70,"width":70,"rotation":-12},
                 "swordVisible":true,"swordFloat":false}""".formatted(url);
        as(admin, put("/admin/site/hero")).content(hero).andExpect(status().isOk());
        mvc.perform(get("/site/hero"))
                .andExpect(jsonPath("$.character.imageUrl").value(url))
                .andExpect(jsonPath("$.character.x").value(40.0))
                .andExpect(jsonPath("$.sword.rotation").value(-12.0))
                .andExpect(jsonPath("$.sword.imageUrl").doesNotExist())
                .andExpect(jsonPath("$.swordFloat").value(false));

        String student = register("Nour Samir", "nour@test.local");
        as(student, put("/admin/site/hero")).content(hero).andExpect(status().isForbidden());
        mvc.perform(multipart("/admin/uploads/images").file(new MockMultipartFile("file", "x.png", "image/png", PNG))
                .header("Authorization", "Bearer " + student)).andExpect(status().isForbidden());
        mvc.perform(multipart("/admin/uploads/images").file(new MockMultipartFile("file", "x.txt", "text/plain", "hi".getBytes()))
                .header("Authorization", "Bearer " + admin)).andExpect(status().isBadRequest());
    }

    @Test
    void assignmentsAreSubmittedReviewedAndExplained() throws Exception {
        String courseId = createCourse("SQL Basics", "200");
        String curriculum = body(as(admin, post("/admin/courses/" + courseId + "/sections")).content("{\"title\":\"Queries\"}"));
        String sectionId = JsonPath.read(curriculum, "$.sections[0].id");
        curriculum = body(as(admin, post("/admin/sections/" + sectionId + "/units")).content("{\"title\":\"SELECT\"}"));
        String unitId = JsonPath.read(curriculum, "$.sections[0].units[0].id");
        curriculum = body(as(admin, post("/admin/units/" + unitId + "/lessons")).content("{\"title\":\"Filtering rows\",\"videoLink\":\"https://v.example/1\"}"));
        String lessonId = JsonPath.read(curriculum, "$.sections[0].units[0].lessons[0].id");

        // Admin adds a link, a file and an assignment with a model solution.
        as(admin, post("/admin/lessons/" + lessonId + "/resources")).content("{\"title\":\"Cheat sheet\",\"url\":\"https://example.com/sql\"}")
                .andExpect(jsonPath("$.resources.length()").value(1));
        String extras = body(mvc.perform(multipart("/admin/lessons/" + lessonId + "/resources/file")
                .file(new MockMultipartFile("file", "schema.sql", "text/plain", "CREATE TABLE t(id int);".getBytes()))
                .param("title", "Starter schema").header("Authorization", "Bearer " + admin)));
        String fileUrl = JsonPath.read(extras, "$.resources[1].downloadUrl");
        extras = body(as(admin, post("/admin/lessons/" + lessonId + "/assignments")).content("""
                {"title":"Active users","instructions":"1. Select users\\n2. Only active ones","language":"sql",
                 "examples":[{"input":"users: Mona (active), Ali","output":"Mona","explanation":"Ali is not active."},{"input":" ","output":"Nobody"}],
                 "starterCode":"SELECT ","solution":"SELECT * FROM users WHERE active;","solutionExplanation":"Filter with WHERE."}"""));
        String assignmentId = JsonPath.read(extras, "$.assignments[0].id");
        as(admin, get("/admin/courses/" + courseId + "/curriculum"))
                .andExpect(jsonPath("$.sections[0].units[0].lessons[0].resourceCount").value(2))
                .andExpect(jsonPath("$.sections[0].units[0].lessons[0].assignmentCount").value(1));

        // Students without access can't see it; enrolled students can, without the solution.
        String student = register("Hana Fathy", "hana@test.local");
        as(student, get("/lessons/" + lessonId + "/extras")).andExpect(status().isForbidden());
        String studentId = JsonPath.read(body(as(admin, get("/admin/students?q=hana"))), "$.items[0].id");
        as(admin, post("/admin/students/" + studentId + "/courses")).content("{\"courseId\":\"" + courseId + "\"}").andExpect(status().isOk());
        as(student, get("/lessons/" + lessonId + "/extras"))
                .andExpect(jsonPath("$.canSubmit").value(true))
                .andExpect(jsonPath("$.assignments[0].solution").doesNotExist())
                .andExpect(jsonPath("$.assignments[0].starterCode").value("SELECT "))
                .andExpect(jsonPath("$.assignments[0].examples.length()").value(2))
                .andExpect(jsonPath("$.assignments[0].examples[0].explanation").value("Ali is not active."))
                .andExpect(jsonPath("$.assignments[0].examples[1].input").doesNotExist());
        String edited = "{\"title\":\"Active users\",\"instructions\":\"1. Select users\\n2. Only active ones\",\"language\":\"sql\",\"starterCode\":\"SELECT \",\"solution\":\"SELECT * FROM users WHERE active;\",\"solutionExplanation\":\"Filter with WHERE.\"%s}";
        as(admin, put("/admin/assignments/" + assignmentId)).content(edited.formatted(",\"examples\":[{\"output\":\" \"}]")).andExpect(status().isBadRequest());
        as(admin, put("/admin/assignments/" + assignmentId)).content(edited.formatted(",\"examples\":[{\"output\":\"Only one\"}]"))
                .andExpect(jsonPath("$.assignments[0].examples.length()").value(1));
        // An admin page from before the examples doesn't send them, and must not delete them.
        as(admin, put("/admin/assignments/" + assignmentId)).content(edited.formatted(""))
                .andExpect(jsonPath("$.assignments[0].examples[0].output").value("Only one"));
        as(student, get(fileUrl.substring("/api".length()))).andExpect(status().isOk());

        // Submit; a second submission waits for the review.
        String submissionId = JsonPath.read(body(as(student, post("/assignments/" + assignmentId + "/submissions"))
                .content("{\"code\":\"SELECT * FROM users;\"}")), "$.id");
        as(student, post("/assignments/" + assignmentId + "/submissions")).content("{\"code\":\"again\"}").andExpect(status().isConflict());
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                as(admin, get("/admin/notifications")).andExpect(jsonPath("$[?(@.type == 'ASSIGNMENT_SUBMITTED')]").exists()));
        as(admin, get("/admin/submissions?status=PENDING")).andExpect(jsonPath("$.items[0].studentName").value("Hana Fathy"));
        as(admin, get("/admin/dashboard")).andExpect(jsonPath("$.pendingSubmissions").value(1));

        // Admin asks for changes; the student now sees the feedback and the model solution.
        as(admin, post("/admin/submissions/" + submissionId + "/review")).content("""
                {"status":"NEEDS_WORK","feedback":"You returned all users — add WHERE active.","correctedSolution":"SELECT * FROM users WHERE active;"}""")
                .andExpect(jsonPath("$.submission.status").value("NEEDS_WORK"));
        as(student, get("/lessons/" + lessonId + "/extras"))
                .andExpect(jsonPath("$.assignments[0].solution").value("SELECT * FROM users WHERE active;"))
                .andExpect(jsonPath("$.assignments[0].submissions[0].feedback").value("You returned all users — add WHERE active."));
        as(student, get("/assignments/me"))
                .andExpect(jsonPath("$[0].latest.status").value("NEEDS_WORK"))
                .andExpect(jsonPath("$[0].courseTitle").value("SQL Basics"));

        // They can try again after feedback.
        as(student, post("/assignments/" + assignmentId + "/submissions")).content("{\"code\":\"SELECT * FROM users WHERE active;\"}")
                .andExpect(status().isCreated());
        as(student, post("/admin/submissions/" + submissionId + "/review")).content("{\"status\":\"APPROVED\",\"feedback\":\"x\"}")
                .andExpect(status().isForbidden());
    }

    /** The Assignments tab: every class of an unlocked course, with what the fight there is worked out from. */
    @Test
    void theBoardListsTheAssignmentsOfUnlockedCourses() throws Exception {
        String courseId = createCourse("Loops and lists", "150");
        String sectionId = JsonPath.read(body(as(admin, post("/admin/courses/" + courseId + "/sections")).content("{\"title\":\"Basics\"}")), "$.sections[0].id");
        String unitId = JsonPath.read(body(as(admin, post("/admin/sections/" + sectionId + "/units")).content("{\"title\":\"Loops\"}")), "$.sections[0].units[0].id");
        as(admin, post("/admin/units/" + unitId + "/lessons")).content("{\"title\":\"No tasks here\"}").andExpect(status().isOk());
        as(admin, post("/admin/units/" + unitId + "/lessons")).content("{\"title\":\"For loops\"}").andExpect(status().isOk());
        String curriculum = body(as(admin, post("/admin/units/" + unitId + "/lessons")).content("{\"title\":\"Not published\",\"draft\":true}"));
        String lessonId = JsonPath.read(curriculum, "$.sections[0].units[0].lessons[1].id");
        String draftId = JsonPath.read(curriculum, "$.sections[0].units[0].lessons[2].id");
        String extras = "";
        for (String title : new String[]{"[Hard] Pyramid", "Count to ten"})
            extras = body(as(admin, post("/admin/lessons/" + lessonId + "/assignments")).content("{\"title\":\"" + title + "\",\"instructions\":\"Do it\",\"language\":\"python\"}"));
        as(admin, post("/admin/lessons/" + draftId + "/assignments")).content("{\"title\":\"Secret\",\"instructions\":\"Do it\",\"language\":\"python\"}").andExpect(status().isOk());
        String assignmentId = JsonPath.read(extras, "$.assignments[0].id");

        mvc.perform(get("/assignments/board")).andExpect(status().isUnauthorized());
        String student = register("Farida Board", "farida.board@test.local");
        as(student, get("/assignments/board")).andExpect(jsonPath("$.length()").value(0));
        String studentId = JsonPath.read(body(as(admin, get("/admin/students?q=farida"))), "$.items[0].id");
        as(admin, post("/admin/students/" + studentId + "/courses")).content("{\"courseId\":\"" + courseId + "\"}").andExpect(status().isOk());

        for (String review : new String[]{"NEEDS_WORK", "APPROVED"}) {
            String submissionId = JsonPath.read(body(as(student, post("/assignments/" + assignmentId + "/submissions")).content("{\"code\":\"print(1)\"}")), "$.id");
            as(admin, post("/admin/submissions/" + submissionId + "/review")).content("{\"status\":\"" + review + "\",\"feedback\":\"ok\"}").andExpect(status().isOk());
        }
        as(student, get("/assignments/board"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Loops and lists"))
                .andExpect(jsonPath("$[0].classes.length()").value(1))
                .andExpect(jsonPath("$[0].classes[0].title").value("For loops"))
                .andExpect(jsonPath("$[0].classes[0].sectionTitle").value("Basics"))
                .andExpect(jsonPath("$[0].classes[0].assignments[0].level").value("HARD"))
                .andExpect(jsonPath("$[0].classes[0].assignments[0].statuses[0]").value("APPROVED"))
                .andExpect(jsonPath("$[0].classes[0].assignments[0].statuses[1]").value("NEEDS_WORK"))
                .andExpect(jsonPath("$[0].classes[0].assignments[1].level").value("EASY"))
                .andExpect(jsonPath("$[0].classes[0].assignments[1].statuses.length()").value(0));
        as(student, get("/lessons/" + lessonId + "/extras"))
                .andExpect(jsonPath("$.lessonTitle").value("For loops"))
                .andExpect(jsonPath("$.courseId").value(courseId))
                .andExpect(jsonPath("$.assignments[0].level").value("HARD"));
    }

    @Test
    void securityRules() throws Exception {
        String student = register("Ali Mostafa", "ali@test.local");
        as(student, get("/admin/students")).andExpect(status().isForbidden());
        as(student, post("/admin/courses")).content("{}").andExpect(status().isForbidden());
        as(student, post("/admin/projects")).content("{}").andExpect(status().isForbidden());
        mvc.perform(get("/payments/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/courses")).andExpect(status().isOk());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ali@test.local\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Incorrect email or password."));
        mvc.perform(post("/auth/students").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").exists());
    }

    @Test
    void ownerProfileHasCvAndLinks() throws Exception {
        String links = """
                {"name":"Test Admin","headline":"Engineer","linkedinUrl":"%s","githubUrl":"https://github.com/test"}""";
        as(admin, put("/admin/profile")).content(links.formatted("https://www.linkedin.com/in/test"))
                .andExpect(status().isOk());
        as(admin, put("/admin/profile")).content(links.formatted("javascript:alert(1)")).andExpect(status().isBadRequest());

        String first = JsonPath.read(body(uploadCv("%PDF-1.7 first")), "$.cvUrl");
        assertThat(first).startsWith("/api/uploads/cv/").endsWith(".pdf");
        mvc.perform(get(first.substring("/api".length()))).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));

        // Saving the text fields leaves the CV alone.
        as(admin, put("/admin/profile")).content(links.formatted("https://www.linkedin.com/in/test"))
                .andExpect(jsonPath("$.cvUrl").value(first))
                .andExpect(jsonPath("$.linkedinUrl").value("https://www.linkedin.com/in/test"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/test"));

        uploadCv("not really a pdf").andExpect(status().isBadRequest());

        // An old CV must stop being reachable once it is replaced or removed.
        String second = JsonPath.read(body(uploadCv("%PDF-1.7 second")), "$.cvUrl");
        mvc.perform(get(first.substring("/api".length()))).andExpect(status().isNotFound());
        as(admin, delete("/admin/profile/cv")).andExpect(jsonPath("$.cvUrl").isEmpty());
        mvc.perform(get(second.substring("/api".length()))).andExpect(status().isNotFound());
    }

    @Test
    void projectsHaveLiveAndCodeLinks() throws Exception {
        String id = JsonPath.read(body(as(admin, post("/admin/projects")).content("""
                {"title":"Shop API","repoUrl":"https://github.com/test/shop","technologies":["Java"," Spring Boot ",""]}""")), "$.id");
        as(admin, put("/admin/projects/" + id)).content("""
                {"title":"Shop API","projectUrl":"https://shop.example","repoUrl":"https://github.com/test/shop","technologies":["Java"," Spring Boot ",""]}""")
                .andExpect(status().isOk());

        String mine = "$[?(@.id=='" + id + "')]";
        mvc.perform(get("/projects")).andExpect(status().isOk())
                .andExpect(jsonPath(mine + ".projectUrl").value("https://shop.example"))
                .andExpect(jsonPath(mine + ".repoUrl").value("https://github.com/test/shop"))
                .andExpect(jsonPath(mine + ".technologies[*]").value(org.hamcrest.Matchers.contains("Java", "Spring Boot")));

        as(admin, post("/admin/projects")).content("{\"title\":\"No links\"}").andExpect(status().isBadRequest());
        as(admin, post("/admin/projects")).content("{\"title\":\"Bad\",\"projectUrl\":\"javascript:alert(1)\"}")
                .andExpect(status().isBadRequest());
        as(admin, delete("/admin/projects/" + id)).andExpect(status().isNoContent());
    }

    @Test
    void aProjectHasItsOwnPage() throws Exception {
        String full = """
                {"title":"Shop","projectUrl":"https://shop.example","role":"Everything","startedOn":"2026-03-01","finishedOn":"2026-06-30","purpose":"For small shops.",
                 "highlights":["Fast: opens in a second"," "],"features":["Cart","Discount codes"],"howBuilt":"A REST API.","challenge":"Payments.","learned":"Tests first.",
                 "screenshots":["/api/uploads/projects/a.webp"],"videoUrl":"https://youtu.be/abcdefghijk"}""";
        String id = JsonPath.read(body(as(admin, post("/admin/projects")).content(full)), "$.id");
        mvc.perform(get("/projects/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("Everything")).andExpect(jsonPath("$.startedOn").value("2026-03-01"))
                .andExpect(jsonPath("$.highlights[*]").value(org.hamcrest.Matchers.contains("Fast: opens in a second")))
                .andExpect(jsonPath("$.features[1]").value("Discount codes")).andExpect(jsonPath("$.screenshots[0]").value("/api/uploads/projects/a.webp"));

        // Each line can be translated on its own.
        as(admin, put("/admin/translations")).content("{\"text\":\"Discount codes\",\"translation\":\"أكواد خصم\"}").andExpect(status().isNoContent());
        mvc.perform(get("/projects/" + id).header("Accept-Language", "ar")).andExpect(jsonPath("$.features[1]").value("أكواد خصم"));

        as(admin, put("/admin/projects/" + id)).content(full.replace("2026-06-30", "2026-01-01")).andExpect(status().isBadRequest());
        as(admin, put("/admin/projects/" + id)).content(full.replace("/api/uploads/projects/a.webp", "javascript:alert(1)")).andExpect(status().isBadRequest());
        as(admin, put("/admin/projects/" + id)).content(full.replace("https://youtu.be/abcdefghijk", "javascript:alert(1)")).andExpect(status().isBadRequest());
        as(admin, delete("/admin/projects/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/projects/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void adminDecidesWhereTheMoneyGoes() throws Exception {
        String settings = "/admin/payment-settings";
        String instapay = "$.methods[?(@.method=='INSTAPAY')]";
        String vodafone = "$.methods[?(@.method=='VODAFONE_CASH')]";
        String body = "{\"instapay\":%s,\"vodafoneCash\":%s}";
        String noVodafone = "{\"on\":false}";
        try {
            // Until something is saved, the server's own settings are used.
            as(admin, get(settings)).andExpect(jsonPath("$.instapay.address").value("owner@instapay")).andExpect(jsonPath("$.instapay.on").value(true))
                    .andExpect(jsonPath("$.vodafoneCash.number").value("01000000000")).andExpect(jsonPath("$.vodafoneCash.on").value(true));
            // InstaPay was saved before Vodafone Cash could be edited here: its number still comes from the server.
            jdbc.update("INSERT INTO payment_settings (id, instapay_address) VALUES (1, 'before@instapay')");
            mvc.perform(get("/payments/methods")).andExpect(jsonPath(instapay + ".receiver").value("before@instapay"))
                    .andExpect(jsonPath(vodafone + ".receiver").value("01000000000"));

            String qr = uploadQr();
            as(admin, put(settings)).content(body.formatted("{\"on\":true,\"address\":\" ryan@instapay \",\"phone\":\"010 1234 5678\",\"qrUrl\":\"" + qr + "\",\"name\":\" Ryan A. \"}",
                    "{\"on\":true,\"number\":\"011 1234 5678\",\"name\":\"Ryan\"}")).andExpect(status().isOk());
            mvc.perform(get("/payments/methods"))
                    .andExpect(jsonPath(instapay + ".receiver").value("ryan@instapay"))
                    .andExpect(jsonPath(instapay + ".receiverPhone").value("01012345678"))
                    .andExpect(jsonPath(instapay + ".accountName").value("Ryan A."))
                    .andExpect(jsonPath(instapay + ".qrUrl").value(qr))
                    .andExpect(jsonPath(vodafone + ".receiver").value("01112345678"))
                    .andExpect(jsonPath(vodafone + ".accountName").value("Ryan"));

            for (String wrong : new String[]{"{\"on\":true,\"address\":\"no at sign\"}", "{\"on\":true,\"phone\":\"12345\"}", "{\"on\":true,\"qrUrl\":\"https://evil.example/qr.png\"}"}) {
                as(admin, put(settings)).content(body.formatted(wrong, noVodafone)).andExpect(status().isBadRequest());
            }
            as(admin, put(settings)).content(body.formatted("{\"on\":false}", "{\"on\":true,\"number\":\"12345\"}")).andExpect(status().isBadRequest());
            as(admin, put(settings)).content("{}").andExpect(status().isBadRequest());

            // A replaced QR code must not stay online, or someone could still pay into the old account.
            String newQr = uploadQr();
            as(admin, put(settings)).content(body.formatted("{\"on\":true,\"qrUrl\":\"" + newQr + "\"}", "{\"on\":false,\"number\":\"01112345678\"}")).andExpect(status().isOk());
            mvc.perform(get(qr.substring("/api".length()))).andExpect(status().isNotFound());
            mvc.perform(get(newQr.substring("/api".length()))).andExpect(status().isOk());
            // Switched off: gone at checkout, but the number is kept for later.
            mvc.perform(get("/payments/methods")).andExpect(jsonPath(instapay + ".qrUrl").value(newQr)).andExpect(jsonPath(vodafone).isEmpty());
            as(admin, get(settings)).andExpect(jsonPath("$.vodafoneCash.number").value("01112345678")).andExpect(jsonPath("$.vodafoneCash.on").value(false));

            // Clearing everything hides both instead of bringing the server's settings back.
            as(admin, put(settings)).content(body.formatted("{\"on\":true}", "{\"on\":true}")).andExpect(status().isOk());
            mvc.perform(get("/payments/methods")).andExpect(jsonPath("$.methods").isEmpty());

            String student = register("Hana Samir", "hana.instapay@test.local");
            as(student, put(settings)).content("{}").andExpect(status().isForbidden());
        } finally {
            jdbc.update("DELETE FROM payment_settings");
        }
    }

    // ------------------------------------------------------------ helpers

    private String uploadQr() throws Exception {
        return JsonPath.read(body(mvc.perform(multipart("/admin/uploads/images")
                .file(new MockMultipartFile("file", "qr.png", "image/png", PNG))
                .param("folder", "payments")
                .header("Authorization", "Bearer " + admin))), "$.url");
    }

    private ResultActions uploadCv(String content) throws Exception {
        return mvc.perform(multipart("/admin/profile/cv")
                .file(new MockMultipartFile("cv", "cv.pdf", "application/pdf", content.getBytes()))
                .header("Authorization", "Bearer " + admin));
    }

    private String createCourse(String title, String price) throws Exception {
        return JsonPath.read(body(as(admin, post("/admin/courses")).content(
                "{\"title\":\"" + title + "\",\"description\":\"d\",\"price\":" + price + ",\"status\":\"ACTIVE\",\"freeLessons\":0}")), "$.id");
    }

    private String register(String name, String email) throws Exception {
        return token(mvc.perform(post("/auth/students").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"password123\"}")));
    }

    private ResultActions submitPayment(String token, String courseId) throws Exception {
        return mvc.perform(multipart("/payments")
                .file(new MockMultipartFile("receipt", "receipt.png", "image/png", PNG))
                .param("courseId", courseId)
                .param("method", "VODAFONE_CASH")
                .param("senderAccount", "010 1234 5678")
                .param("contactPhone", "+201112345678".replace("+20", "0"))
                .header("Authorization", "Bearer " + token));
    }

    /** Builder pre-set with the bearer token and a JSON content type. Call {@code .content(..)} then it runs. */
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

    /** Small fluent wrapper so tests read as {@code as(user, post(..)).content(..).andExpect(..)}. */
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
