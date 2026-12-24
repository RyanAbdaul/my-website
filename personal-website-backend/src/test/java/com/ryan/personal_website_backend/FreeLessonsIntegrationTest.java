package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What people can watch before they pay: the first videos, chosen videos and whole units. */
class FreeLessonsIntegrationTest extends AdminTestSupport {

    String course;
    String section;
    String unit1;
    String unit2;

    @BeforeEach
    void paidCourseWithTwoUnits() throws Exception {
        course = read(as(admin, post("/admin/courses"), course("")), "$.id");
        section = read(as(admin, post("/admin/courses/" + course + "/sections"), "{\"title\":\"Basics\"}"), "$.sections[0].id");
        unit1 = read(as(admin, post("/admin/sections/" + section + "/units"), "{\"title\":\"U1\"}"), "$.sections[0].units[0].id");
        unit2 = read(as(admin, post("/admin/sections/" + section + "/units"), "{\"title\":\"U2\"}"), "$.sections[0].units[1].id");
        addLessons(unit1, "A", "B", "C");
        addLessons(unit2, "D", "E");
    }

    @Test
    void theFirstThreeVideosAreFreeUnlessTheAdminChoosesAnotherNumber() throws Exception {
        assertThat(watchable()).containsExactly("A", "B", "C");
        ok(as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":4")));
        assertThat(watchable()).containsExactly("A", "B", "C", "D");
        // Saving the course without the number keeps it.
        ok(as(admin, put("/admin/courses/" + course), course("")));
        assertThat(watchable()).containsExactly("A", "B", "C", "D");
        ok(as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":0")));
        assertThat(watchable()).isEmpty();
        as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":-1")).andExpect(status().isBadRequest());
    }

    @Test
    void theNumberFollowsTheOrderAndSkipsDrafts() throws Exception {
        ok(as(admin, put("/admin/lessons/" + lesson("E") + "/move"), "{\"targetId\":\"" + unit1 + "\",\"position\":1}"));
        assertThat(watchable()).containsExactly("E", "A", "B");
        ok(as(admin, put("/admin/lessons/" + lesson("E")), "{\"title\":\"E\",\"videoLink\":\"https://v.example/E\",\"draft\":true}"));
        assertThat(watchable()).containsExactly("A", "B", "C");
    }

    @Test
    void theNumberNeverGivesAwayAWholePaidCourse() throws Exception {
        ok(as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":50")));
        assertThat(watchable()).containsExactly("A", "B", "C", "D");
        ok(as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":50").replace("\"price\":500", "\"price\":0")));
        assertThat(watchable()).containsExactly("A", "B", "C", "D", "E");
    }

    @Test
    void aWholeUnitCanBeFreeIncludingVideosAddedLater() throws Exception {
        ok(as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":0")));
        ok(as(admin, put("/admin/units/" + unit2), "{\"title\":\"U2\",\"freePreview\":true}"));
        assertThat(watchable()).containsExactly("D", "E");
        addLessons(unit2, "F");
        // Renaming doesn't lock it again.
        ok(as(admin, put("/admin/units/" + unit2), "{\"title\":\"Renamed\"}"));
        assertThat(watchable()).containsExactly("D", "E", "F");

        // The videos themselves aren't marked, so closing the unit closes them all.
        String outline = ok(as(admin, get("/admin/courses/" + course + "/curriculum")));
        assertThat((List<Boolean>) JsonPath.read(outline, "$.sections[0].units[1].lessons[*].freePreview")).containsOnly(false);
        assertThat((List<Boolean>) JsonPath.read(outline, "$.sections[0].units[1].lessons[*].free")).containsOnly(true);
        ok(as(admin, put("/admin/units/" + unit2), "{\"title\":\"U2\",\"freePreview\":false}"));
        assertThat(watchable()).isEmpty();
    }

    @Test
    void theFilesOfAFreeVideoAreOpenAndTheRestStayLocked() throws Exception {
        ok(as(admin, put("/admin/courses/" + course), course(",\"freeLessons\":2")));
        String student = register("Mona", "mona@tools.test");
        ok(as(student, get("/lessons/" + lesson("A") + "/extras")));
        as(student, get("/lessons/" + lesson("D") + "/extras")).andExpect(status().isForbidden());
        ok(as(admin, put("/admin/units/" + unit2), "{\"title\":\"U2\",\"freePreview\":true}"));
        ok(as(student, get("/lessons/" + lesson("D") + "/extras")));
        as(student, get("/lessons/" + lesson("C") + "/extras")).andExpect(status().isForbidden());
    }

    private static String course(String more) {
        return "{\"title\":\"SQL\",\"description\":\"d\",\"price\":500,\"status\":\"ACTIVE\"" + more + "}";
    }

    private void addLessons(String unit, String... titles) throws Exception {
        for (String title : titles) {
            ok(as(admin, post("/admin/units/" + unit + "/lessons"), "{\"title\":\"" + title + "\",\"videoLink\":\"https://v.example/" + title + "\"}"));
        }
    }

    private String lesson(String title) throws Exception {
        List<String> ids = read(as(admin, get("/admin/courses/" + course + "/curriculum")), "$.sections[*].units[*].lessons[?(@.title == '" + title + "')].id");
        return ids.getFirst();
    }

    /** The titles of the videos a visitor without an account gets a link for. */
    private List<String> watchable() throws Exception {
        return read(mvc.perform(get("/courses/" + course + "/curriculum")), "$[*].units[*].lessons[?(@.videoLink && @.locked == false)].title");
    }
}
