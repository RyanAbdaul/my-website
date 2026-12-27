package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Submitted code is checked in the background, for the admin's eyes only. A stand-in plays the code runner. */
class CodeCheckIntegrationTest extends AdminTestSupport {

    static final ServerSocket RUNNER = standIn();
    static final Queue<String> ASKED = new ConcurrentLinkedQueue<>();
    static volatile boolean down;

    /** Says PASSED when the answer is the model solution, FAILED otherwise. */
    private static ServerSocket standIn() {
        try {
            ServerSocket server = new ServerSocket(0, 10, InetAddress.getLoopbackAddress());
            Thread.ofPlatform().daemon().start(() -> {
                while (!server.isClosed()) {
                    try (Socket socket = server.accept()) {
                        String request = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)).readLine();
                        if (down) continue;
                        ASKED.add(request);
                        boolean same = JsonPath.read(request, "$.code").equals(JsonPath.read(request, "$.solution"));
                        socket.getOutputStream().write(("{\"result\":\"" + (same ? "PASSED" : "FAILED") + "\",\"reason\":null,\"notes\":[],\"cases\":[{\"error\":\"SECRET-CHECK\"}]}\n").getBytes(StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        // The next one is still answered.
                    }
                }
            });
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void runner(DynamicPropertyRegistry registry) {
        registry.add("app.code-runner", () -> "127.0.0.1:" + RUNNER.getLocalPort());
    }

    @AfterAll
    static void close() throws IOException {
        RUNNER.close();
    }

    String lesson;
    String student;

    @BeforeEach
    void aCourseAndAStudent() throws Exception {
        down = false;
        ASKED.clear();
        String course = read(as(admin, post("/admin/courses"), "{\"title\":\"Python\",\"description\":\"d\",\"price\":100,\"status\":\"ACTIVE\",\"freeLessons\":0}"), "$.id");
        String section = read(as(admin, post("/admin/courses/" + course + "/sections"), "{\"title\":\"Basics\"}"), "$.sections[0].id");
        String unit = read(as(admin, post("/admin/sections/" + section + "/units"), "{\"title\":\"U1\"}"), "$.sections[0].units[0].id");
        lesson = read(as(admin, post("/admin/units/" + unit + "/lessons"), "{\"title\":\"Functions\"}"), "$.sections[0].units[0].lessons[0].id");
        student = register("Mona", "mona@tools.test");
        String code = read(as(admin, post("/admin/access-codes"), "{\"courseId\":\"" + course + "\",\"maxRedemptions\":1}"), "$.code");
        ok(as(student, post("/access-codes/redeem"), "{\"code\":\"" + code + "\"}"));
    }

    @Test
    void theAdminSeesTheResultAndTheStudentNeverDoes() throws Exception {
        String wrong = submit(assignment("Double", CHECKS), "def double(x): return x");
        String right = submit(assignment("Double again", CHECKS), "def double(x): return x * 2");
        await().atMost(Duration.ofSeconds(40)).untilAsserted(() -> {
            as(admin, get("/admin/submissions/" + wrong)).andExpect(jsonPath("$.submission.checkResult").value("FAILED"));
            as(admin, get("/admin/submissions/" + right)).andExpect(jsonPath("$.submission.checkResult").value("PASSED"))
                    .andExpect(jsonPath("$.check.cases[0].error").value("SECRET-CHECK"));
        });
        assertThat((String) JsonPath.read(ASKED.peek(), "$.cases[0].before")).isEqualTo("n = 2");
        assertThat((String) JsonPath.read(ASKED.peek(), "$.cases[0].after")).isEqualTo("double(n)");

        // A pass still waits for the review, and the filter works together with the status.
        assertThat(filtered("status=PENDING&check=PASSED")).containsExactly("Double again");
        assertThat(filtered("status=PENDING&check=FAILED,PASSED_LOOSELY")).containsExactly("Double");
        assertThat(filtered("status=APPROVED&check=PASSED")).isEmpty();
        assertThat(filtered("status=PENDING")).hasSize(2);

        for (String page : List.of("/lessons/" + lesson + "/extras", "/assignments/me", "/assignments/board")) {
            assertThat(ok(as(student, get(page)))).doesNotContain("SECRET-CHECK").doesNotContainIgnoringCase("check").doesNotContain("PASSED", "FAILED");
        }
        as(student, get("/admin/submissions/" + right)).andExpect(status().isForbidden());
        as(student, post("/admin/submissions/" + right + "/check"), "").andExpect(status().isForbidden());

        // A review keeps the result.
        as(admin, post("/admin/submissions/" + right + "/review"), "{\"status\":\"APPROVED\",\"feedback\":\"Good\"}")
                .andExpect(jsonPath("$.submission.checkResult").value("PASSED"));
    }

    /** Nothing to prepare, type or call: the program just runs, and what it prints is compared. */
    @Test
    void aCheckWithNothingFilledInStillCounts() throws Exception {
        String assignment = assignment("Print it", "[{}]");
        String id = submit(assignment, "def double(x): return x * 2");
        await().atMost(Duration.ofSeconds(40)).untilAsserted(() -> as(admin, get("/admin/submissions/" + id))
                .andExpect(jsonPath("$.submission.checkResult").value("PASSED")));
        assertThat((Integer) JsonPath.read(ASKED.peek(), "$.cases.length()")).isEqualTo(1);
        // The form gets it back, so saving the assignment doesn't lose it.
        as(admin, get("/admin/lessons/" + lesson + "/extras")).andExpect(jsonPath("$.assignments[0].checks.length()").value(1));
    }

    @Test
    void withoutChecksNothingRuns() throws Exception {
        String id = submit(assignment("Explain", "[]"), "because");
        as(admin, get("/admin/submissions/" + id)).andExpect(jsonPath("$.submission.checkResult").value("UNCHECKED")).andExpect(jsonPath("$.check").doesNotExist());
        assertThat(ASKED).isEmpty();
    }

    @Test
    void aRunnerThatIsDownIsAskedAgainAndGivenUpOnAfterTenMinutes() throws Exception {
        down = true;
        String id = submit(assignment("Double", CHECKS), "def double(x): return x * 2");
        Thread.sleep(3000);
        as(admin, get("/admin/submissions/" + id)).andExpect(jsonPath("$.submission.checkResult").value("WAITING"));
        jdbc.update("UPDATE assignment_submissions SET check_asked_at = now() - interval '11 minutes'");
        await().atMost(Duration.ofSeconds(40)).untilAsserted(() -> as(admin, get("/admin/submissions/" + id))
                .andExpect(jsonPath("$.submission.checkResult").value("UNCHECKED"))
                .andExpect(jsonPath("$.check.reason").value("The code runner didn't answer for 10 minutes.")));

        down = false;
        as(admin, post("/admin/submissions/" + id + "/check"), "").andExpect(jsonPath("$.submission.checkResult").value("WAITING"));
        await().atMost(Duration.ofSeconds(40)).untilAsserted(() -> as(admin, get("/admin/submissions/" + id))
                .andExpect(jsonPath("$.submission.checkResult").value("PASSED")));
    }

    @Test
    void theAdminTriesAndEditsTheChecks() throws Exception {
        as(admin, post("/admin/assignments/try-checks"), "{\"language\":\"python\",\"solution\":\"print(1)\",\"checks\":[{}]}")
                .andExpect(jsonPath("$.result").value("PASSED"));
        down = true;
        as(admin, post("/admin/assignments/try-checks"), "{\"language\":\"python\",\"solution\":\"print(1)\",\"checks\":[{}]}").andExpect(status().isConflict());
        as(student, post("/admin/assignments/try-checks"), "{\"language\":\"python\",\"solution\":\"print(1)\",\"checks\":[{}]}").andExpect(status().isForbidden());

        String id = assignment("Double", CHECKS);
        // An admin page from before the checks doesn't send them, and must not delete them.
        as(admin, put("/admin/assignments/" + id), "{\"title\":\"Double\",\"instructions\":\"Do it\",\"language\":\"python\"}")
                .andExpect(jsonPath("$.assignments[0].checks[0].after").value("double(n)"));
        as(admin, put("/admin/assignments/" + id), "{\"title\":\"Double\",\"instructions\":\"Do it\",\"language\":\"python\",\"checks\":[{\"typed\":\"5\"},{\"before\":\" \"}]}")
                .andExpect(jsonPath("$.assignments[0].checks.length()").value(2))
                .andExpect(jsonPath("$.assignments[0].checks[0].typed").value("5"));
    }

    static final String CHECKS = "[{\"before\":\"n = 2\",\"typed\":null,\"after\":\"double(n)\"}]";

    private String assignment(String title, String checks) throws Exception {
        List<String> ids = read(as(admin, post("/admin/lessons/" + lesson + "/assignments"), "{\"title\":\"" + title
                + "\",\"instructions\":\"Do it\",\"language\":\"python\",\"solution\":\"def double(x): return x * 2\",\"checks\":" + checks + "}"), "$.assignments[*].id");
        return ids.getLast();
    }

    private String submit(String assignment, String code) throws Exception {
        String answer = ok(as(student, post("/assignments/" + assignment + "/submissions"), "{\"code\":\"" + code + "\"}"));
        assertThat(answer).doesNotContainIgnoringCase("check");
        return JsonPath.read(answer, "$.id");
    }

    private List<String> filtered(String query) throws Exception {
        return read(as(admin, get("/admin/submissions?" + query)), "$.items[*].assignmentTitle");
    }
}
