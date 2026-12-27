package com.ryan.personal_website_backend;

import com.jayway.jsonpath.JsonPath;
import com.ryan.personal_website_backend.shared.Translations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ServicesIntegrationTest extends AdminTestSupport {

    /** The account that sends the requests. */
    private String client;

    @BeforeEach
    void aClientAndFiftyPoundsForADollar() throws Exception {
        jdbc.update("UPDATE exchange_rate SET usd_to_egp = 50");
        client = register("Client", "client@tools.test");
    }

    @Test
    void pricesFollowTheDollarAndTheAdmin() throws Exception {
        mvc.perform(get("/services"))
                .andExpect(jsonPath("$.plans[*].code").value(contains("SMALL", "MEDIUM", "LARGE", "XLARGE", "HUGE")))
                .andExpect(jsonPath("$.plans[0].monthly").value(440))          // 8.78 * 50 = 439
                .andExpect(jsonPath("$.plans[0].setup").value(140))            // 2.74 * 50 = 137
                .andExpect(jsonPath("$.plans[0].extras.BACKUPS").value(115))   // the plan's own backup price, 2.28
                .andExpect(jsonPath("$.plans[0].extras.LOAD_BALANCER").value(440))   // a second server
                .andExpect(jsonPath("$.plans[0].extras.ADMIN_PANEL").value(100))     // pounds
                .andExpect(jsonPath("$.plans[0].extras.NEON_1").value(0))
                .andExpect(jsonPath("$.plans[0].extras.NEON_5").value(1095));        // 21.89 * 50
        jdbc.update("UPDATE exchange_rate SET usd_to_egp = 100");
        mvc.perform(get("/services")).andExpect(jsonPath("$.plans[0].monthly").value(880))
                .andExpect(jsonPath("$.plans[0].extras.ADMIN_PANEL").value(100)); // pounds ignore the dollar

        String prices = ok(as(admin, get("/admin/service-prices")));
        String changed = prices.replace("\"usdMonth\":8.78", "\"usdMonth\":10.00").replaceFirst("(\"code\":\"SEO\".*?\"active\":)true", "$1false");
        ok(as(admin, put("/admin/service-prices"), changed));
        mvc.perform(get("/services"))
                .andExpect(jsonPath("$.plans[0].monthly").value(1000))
                .andExpect(jsonPath("$.plans[0].extras.SEO").doesNotExist());
        as(admin, put("/admin/service-prices"), prices.replace("\"usdMonth\":8.78", "\"usdMonth\":-1")).andExpect(status().isBadRequest());
        ok(as(admin, put("/admin/service-prices"), prices));
    }

    @Test
    void onlyAnAccountCanAskForAProject() throws Exception {
        MockMultipartHttpServletRequestBuilder visitor = multipart("/services/requests");
        visitor.param("service", "BUG_FIX");
        for (List<String> field : FIELDS) visitor.param(field.get(0), field.get(1));
        mvc.perform(visitor).andExpect(status().isUnauthorized());
        as(admin, get("/admin/service-requests")).andExpect(jsonPath("$.totalItems").value(0));

        String id = read(mvc.perform(form("BUG_FIX")), "$.id");
        as(client, get("/services/mine")).andExpect(jsonPath("$[*].id").value(contains(id)));
        mvc.perform(get("/services/requests/" + id)).andExpect(status().isOk()); // the link itself still opens for everyone
    }

    @Test
    void aClientSendsARequestWithFiles() throws Exception {
        mvc.perform(form("WEBSITE_MANAGED").file(html()).param("plan", "SMALL").param("extras", "BACKUPS", "FIREWALL", "NOT_REAL"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines[*].code").value(contains("SERVER", "SETUP", "MANAGED", "BACKUPS", "FIREWALL")))
                .andExpect(jsonPath("$.lines[*].egp").value(contains(440, 140, 250, 115, 0)));

        String id = read(as(admin, get("/admin/service-requests?status=NEW")), "$.items[0].id");
        as(admin, get("/admin/service-requests/" + id))
                .andExpect(jsonPath("$.phone").value("+201012345678"))
                .andExpect(jsonPath("$.lines", hasSize(5)))
                .andExpect(jsonPath("$.files[0].name").value("design.html"));
        as(admin, get("/admin/service-requests/" + id + "/files/0"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment")))
                .andExpect(content().contentType("application/octet-stream"))
                .andExpect(content().string("<h1>Shop</h1>"));
        mvc.perform(get("/admin/service-requests/" + id + "/files/0")).andExpect(status().isUnauthorized());
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting[0].link").value("/admin/requests/" + id));
        await().untilAsserted(() -> as(admin, get("/admin/notifications"))
                .andExpect(jsonPath("$[*].link").value(hasItem("/admin/requests/" + id))));

        as(admin, put("/admin/service-requests/" + id), "{\"status\":\"CONTACTED\",\"amountDue\":1305,\"adminNote\":\"Call on Sunday\"}")
                .andExpect(jsonPath("$.adminNote").value("Call on Sunday"));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting", hasSize(0)));
        ok(as(admin, delete("/admin/service-requests/" + id)));
        as(admin, get("/admin/service-requests/" + id)).andExpect(status().isNotFound());
        as(admin, get("/admin/trash")).andExpect(jsonPath("$.items[*].kind").value(hasItem("service-request")));
    }

    @Test
    void otherServicesHaveNoPriceAndMistakesAreExplained() throws Exception {
        mvc.perform(form("BUG_FIX")).andExpect(status().isCreated()).andExpect(jsonPath("$.lines", hasSize(0)));
        mvc.perform(form("WEBSITE_CODE").param("plan", "SMALL")).andExpect(jsonPath("$.lines", hasSize(0))).andExpect(jsonPath("$.amountDue").isEmpty());
        mvc.perform(form("WEBSITE_HANDOVER").param("plan", "SMALL").param("extras", "DATABASE", "NEON_5"))
                .andExpect(jsonPath("$.error").value("Choose only one database."));
        mvc.perform(form("WEBSITE_HANDOVER").param("plan", "SMALL").param("extras", "LOAD_BALANCER"))
                .andExpect(jsonPath("$.lines[*].egp").value(contains(440, 280, 440))); // both servers have to be started
        mvc.perform(form("WEBSITE_HANDOVER")).andExpect(jsonPath("$.error").value("Choose a plan."));
        mvc.perform(form("BUG_FIX").file(new MockMultipartFile("files", "virus.exe", null, new byte[]{1}))).andExpect(status().isBadRequest());
        for (List<String> wrong : List.of(List.of("phone", "123"), List.of("email", "mona"), List.of("sampleUrl", "javascript:alert(1)"), List.of("description", " "))) {
            var request = multipart("/services/requests").param("service", "FEATURE").header("Authorization", "Bearer " + client);
            for (List<String> field : FIELDS) request.param(field.get(0), field.get(0).equals(wrong.get(0)) ? wrong.get(1) : field.get(1));
            mvc.perform(request).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(containsString(" ")));
        }
        mvc.perform(get("/admin/service-requests")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientsPayWithAScreenshotLikeStudents() throws Exception {
        String id = read(mvc.perform(form("WEBSITE_HANDOVER").param("plan", "SMALL")), "$.id");
        String page = "/payments/services/" + id;
        // First the list of what they get, and their yes to it.
        mvc.perform(get(page)).andExpect(jsonPath("$.amount").isEmpty());
        mvc.perform(receipt(page)).andExpect(status().isConflict());
        ok(as(admin, put("/admin/service-requests/" + id), "{\"status\":\"CONTACTED\",\"amountDue\":580,\"included\":\"Three pages\"}"));
        mvc.perform(get(page)).andExpect(jsonPath("$.amount").isEmpty());
        ok(mvc.perform(post("/services/requests/" + id + "/agree")));
        mvc.perform(get(page)).andExpect(jsonPath("$.amount").value(580)).andExpect(jsonPath("$.payments", hasSize(0)));

        ok(mvc.perform(receipt(page)));
        mvc.perform(receipt(page)).andExpect(status().isConflict());
        String payment = read(as(admin, get("/admin/payments?status=PENDING")), "$.items[0].id");
        as(admin, get("/admin/payments/" + payment))
                .andExpect(jsonPath("$.serviceRequestId").value(id))
                .andExpect(jsonPath("$.courseTitle").value("Website, small plan"))
                .andExpect(jsonPath("$.contactPhone").value("+201012345678"));

        ok(as(admin, post("/admin/payments/" + payment + "/reject"), "{\"reason\":\"Unclear\"}"));
        mvc.perform(get(page)).andExpect(jsonPath("$.amount").value(580)).andExpect(jsonPath("$.payments[0].adminNote").value("Unclear"));
        ok(mvc.perform(receipt(page)));
        payment = read(as(admin, get("/admin/payments?status=PENDING")), "$.items[0].id");
        ok(as(admin, post("/admin/payments/" + payment + "/approve")));
        mvc.perform(get(page)).andExpect(jsonPath("$.amount").isEmpty()).andExpect(jsonPath("$.payments[0].status").value("APPROVED"));
        mvc.perform(receipt(page)).andExpect(status().isConflict());

        // A bug has no price until the admin sets one; the same way asks for the next month of a website.
        id = read(mvc.perform(form("BUG_FIX")), "$.id");
        page = "/payments/services/" + id;
        mvc.perform(receipt(page)).andExpect(status().isConflict());
        ok(as(admin, put("/admin/service-requests/" + id), "{\"status\":\"IN_PROGRESS\",\"amountDue\":350}"));
        mvc.perform(get(page)).andExpect(jsonPath("$.amount").value(350));
        mvc.perform(get("/payments/services/" + java.util.UUID.randomUUID())).andExpect(status().isNotFound());
    }

    private static MockMultipartHttpServletRequestBuilder receipt(String page) {
        MockMultipartHttpServletRequestBuilder request = multipart(page).file(new MockMultipartFile("receipt", "r.png", "image/png", new byte[]{1, 2}));
        request.param("method", "VODAFONE_CASH").param("senderAccount", "01012345678");
        return request;
    }

    @Test
    void theProjectPageCarriesTermsAndMessagesBothWays() throws Exception {
        String id = read(mvc.perform(form("WEBSITE_CODE")), "$.id");
        String project = "/services/requests/" + id;
        String all = ok(mvc.perform(get(project)).andExpect(jsonPath("$.status").value("NEW")).andExpect(jsonPath("$.terms").isEmpty()));
        org.assertj.core.api.Assertions.assertThat(all).doesNotContain("منى", "mona@", "+2010"); // the link can be passed on
        mvc.perform(post(project + "/agree")).andExpect(status().isConflict());

        String terms = "{\"status\":\"CONTACTED\",\"included\":\"%s\",\"changeRounds\":2,\"changeRoundsUsed\":%d,\"deliveryDate\":\"2027-01-20\",\"refundRule\":\"Before I start\",\"waitingFor\":\"Your logo\",\"previewUrl\":\"https://preview.example\"}";
        ok(as(admin, put("/admin/service-requests/" + id), terms.formatted("Three pages", 0)));
        mvc.perform(post(project + "/agree"))
                .andExpect(jsonPath("$.status").value("AGREED")).andExpect(jsonPath("$.waitingFor").value("Your logo"))
                .andExpect(jsonPath("$.terms.deliveryDate").value("2027-01-20")).andExpect(jsonPath("$.terms.agreedAt").isNotEmpty());
        // Counting a used round keeps the yes; new words need a new one.
        as(admin, put("/admin/service-requests/" + id), terms.formatted("Three pages", 1)).andExpect(jsonPath("$.agreedAt").isNotEmpty());
        as(admin, put("/admin/service-requests/" + id), terms.formatted("Two pages", 1)).andExpect(jsonPath("$.agreedAt").isEmpty());

        as(admin, get("/admin/service-requests/waiting")).andExpect(jsonPath("$.count").value(0));
        ok(mvc.perform(message(project + "/messages", "The form is broken").file(html()).param("problem", "true")));
        mvc.perform(message(project + "/messages", " ")).andExpect(status().isBadRequest());
        as(admin, get("/admin/service-requests/waiting")).andExpect(jsonPath("$.count").value(1));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting[0].kind").value("CLIENT_PROBLEM"));
        await().untilAsserted(() -> as(admin, get("/admin/notifications")).andExpect(jsonPath("$[*].title").value(hasItem("منى أحمد reported a problem"))));

        ok(mvc.perform(message("/admin/service-requests/" + id + "/messages", "Fixed, please look").file(html()).header("Authorization", "Bearer " + admin)));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting", hasSize(0)));
        String file = read(mvc.perform(get(project)).andExpect(jsonPath("$.messages[*].fromClient").value(contains(true, false))), "$.messages[1].files[0].url");
        mvc.perform(get(file.substring("/api".length())))
                .andExpect(header().string("Content-Disposition", startsWith("attachment"))).andExpect(content().string("<h1>Shop</h1>"));
        String other = read(mvc.perform(form("BUG_FIX")), "$.id");
        mvc.perform(get(file.substring("/api".length()).replace(id, other))).andExpect(status().isNotFound());
        mvc.perform(message("/admin/service-requests/" + id + "/messages", "Hi")).andExpect(status().isUnauthorized());

        ok(as(admin, delete("/admin/service-requests/" + id)));
        mvc.perform(get(project)).andExpect(status().isNotFound());
        mvc.perform(message(project + "/messages", "Hello?")).andExpect(status().isNotFound());
    }

    @Test
    void hostingWhatAClientAlreadyHas() throws Exception {
        mvc.perform(form("HOST_FRONTEND").param("extras", "DOMAIN", "ADMIN_PANEL")).andExpect(jsonPath("$.lines[*].code").value(contains("DOMAIN")));
        mvc.perform(form("HOST_FRONTEND")).andExpect(jsonPath("$.lines", hasSize(0))).andExpect(jsonPath("$.amountDue").isEmpty());
        mvc.perform(form("HOST_WEBSITE").param("plan", "SMALL").param("extras", "MANAGED", "ADMIN_PANEL")) // not my code, so no admin panel
                .andExpect(jsonPath("$.lines[*].code").value(contains("SERVER", "SETUP", "MANAGED")));
        mvc.perform(form("HOST_WEBSITE")).andExpect(jsonPath("$.error").value("Choose a plan."));
        mvc.perform(form("HOST_DATABASE").param("extras", "NEON_5")).andExpect(jsonPath("$.lines[*].code").value(contains("NEON_5"))).andExpect(jsonPath("$.amountDue").value(1095));
        mvc.perform(form("HOST_DATABASE").param("extras", "NEON_1")).andExpect(jsonPath("$.amountDue").isEmpty());
        mvc.perform(form("HOST_DATABASE")).andExpect(jsonPath("$.error").value("Choose a size for the database."));
        mvc.perform(form("HOST_DATABASE").param("plan", "SMALL").param("extras", "DATABASE", "BACKUPS"))
                .andExpect(jsonPath("$.lines[*].code").value(contains("SERVER", "SETUP", "BACKUPS", "DATABASE")));
    }

    @Test
    void clientsAddThingsAndMoveToABiggerServer() throws Exception {
        String id = read(mvc.perform(form("WEBSITE_MANAGED").param("plan", "SMALL").param("extras", "BACKUPS", "NEON_1")), "$.id"); // 440 + 250 + 115 a month, 140 once
        String changes = "/services/requests/" + id + "/changes";
        jdbc.update("UPDATE service_requests SET amount_due = NULL, status = 'DONE'"); // all paid

        // The bigger server is 130 more, its backups 115 more; the email is 250 once. What they have isn't sold twice.
        String wish = "{\"plan\":\"MEDIUM\",\"extras\":[\"EMAIL\",\"BACKUPS\",\"MANAGED\",\"NOT_REAL\"],\"note\":\"This week please\"}";
        mvc.perform(json(changes + "/preview", wish))
                .andExpect(jsonPath("$.lines[*].code").value(contains("SERVER", "BACKUPS", "EMAIL")))
                .andExpect(jsonPath("$.dueNow").value(495)).andExpect(jsonPath("$.monthly").value(1050));
        String change = read(mvc.perform(json(changes, wish)).andExpect(jsonPath("$.plan").value("SMALL")), "$.changes[0].id");
        mvc.perform(json(changes, "{}")).andExpect(status().isBadRequest());
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting[0].kind").value("CLIENT_CHANGE"));
        as(admin, get("/admin/service-requests/waiting")).andExpect(jsonPath("$.count").value(1));

        String move = "/admin/service-requests/" + id + "/changes/" + change + "/status";
        as(admin, post(move), "{\"status\":\"DELIVERED\"}").andExpect(status().isConflict());
        as(admin, post(move), "{\"status\":\"BUILDING\"}").andExpect(jsonPath("$[0].status").value("BUILDING"));
        as(admin, post(move), "{\"status\":\"BUILDING\"}").andExpect(status().isConflict()); // not twice
        as(admin, get("/admin/service-requests/" + id)).andExpect(jsonPath("$.plan").value("MEDIUM")).andExpect(jsonPath("$.amountDue").value(495))
                .andExpect(jsonPath("$.lines[?(@.code == 'SERVER')].egp").value(contains(570.0)))
                .andExpect(jsonPath("$.lines[?(@.code == 'BACKUPS')].egp").value(contains(230.0)));
        ok(as(admin, post(move), "{\"status\":\"DELIVERED\"}"));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting", hasSize(0)));

        // Another database takes the place of the one they had, and a smaller server gives no money back.
        mvc.perform(json(changes + "/preview", "{\"extras\":[\"NEON_5\"]}")).andExpect(jsonPath("$.dueNow").value(1095)).andExpect(jsonPath("$.monthly").value(2145));
        mvc.perform(json(changes + "/preview", "{\"plan\":\"SMALL\"}")).andExpect(jsonPath("$.dueNow").value(140)).andExpect(jsonPath("$.monthly").value(805));
    }

    @Test
    void offersWaitForTheClientsYes() throws Exception {
        String id = read(mvc.perform(form("BUG_FIX")), "$.id");
        String project = "/services/requests/" + id;
        ok(as(admin, put("/admin/service-requests/" + id), "{\"status\":\"IN_PROGRESS\"}"));
        ok(as(admin, post("/admin/service-requests/" + id + "/offers"), "{\"title\":\"Monthly checkup\",\"text\":\"I look for new bugs\",\"once\":100,\"monthly\":50}"));
        String offer = read(mvc.perform(get(project)).andExpect(jsonPath("$.changes[0].dueNow").value(150)), "$.changes[0].id");
        mvc.perform(json(project + "/changes/" + offer + "/answer", "{\"accept\":true}"))
                .andExpect(jsonPath("$.changes[0].status").value("BUILDING")).andExpect(jsonPath("$.lines[0].en").value("Monthly checkup"));
        mvc.perform(json(project + "/changes/" + offer + "/answer", "{\"accept\":true}")).andExpect(status().isConflict());
        mvc.perform(get("/payments/services/" + id)).andExpect(jsonPath("$.amount").value(150));

        // Something in their own words gets a price first, then their yes.
        String wish = read(mvc.perform(json(project + "/changes", "{\"note\":\"A dark theme\"}")), "$.changes[0].id");
        ok(as(admin, post("/admin/service-requests/" + id + "/changes/" + wish + "/price"), "{\"title\":\"Dark theme\",\"once\":300}"));
        mvc.perform(json(project + "/changes/" + wish + "/answer", "{\"accept\":false}")).andExpect(jsonPath("$.changes[0].status").value("DECLINED"));
        mvc.perform(get("/payments/services/" + id)).andExpect(jsonPath("$.amount").value(150));

        // Everyone gets a shared offer once, however many projects they have.
        ok(mvc.perform(form("FEATURE")));
        as(admin, post("/admin/service-offers"), "{\"title\":\"New year\"}").andExpect(jsonPath("$.clients").value(1));
        mvc.perform(json("/admin/service-offers", "{\"title\":\"Mine\"}")).andExpect(status().isUnauthorized());
        String other = read(mvc.perform(form("BUG_FIX")), "$.id");
        mvc.perform(json("/services/requests/" + other + "/changes/" + offer + "/answer", "{\"accept\":false}")).andExpect(status().isNotFound());
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder json(String url, String body) {
        return post(url).contentType(org.springframework.http.MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void thingsToAddHaveAFixedPriceOrAreFree() throws Exception {
        String services = ok(mvc.perform(get("/services")));
        List<String> names = JsonPath.read(services, "$.packages[*].titleEn");
        assertThat(names).contains("An ATS system for hiring", "An attendance system", "A Quran app with tasmi'").doesNotContain("Zoho or JazzHR, set up for you");
        assertThat(JsonPath.<List<String>>read(services, "$.packages[?(@.area == 'CODE')].techName")).containsExactly("E-wallet", "JWT, authorization", "Database schema");
        assertThat(JsonPath.<List<Number>>read(services, "$.packages[?(@.area == 'CODE')].price")).allMatch(price -> price.doubleValue() == 0);

        String wallet = JsonPath.<List<String>>read(services, "$.packages[?(@.techName == 'E-wallet')].id").getFirst();
        mvc.perform(form("CUSTOM").param("packageId", wallet)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.lines[0].code").value("WORK")).andExpect(jsonPath("$.lines[0].egp").value(0)).andExpect(jsonPath("$.amountDue").doesNotExist());

        String priced = """
                {"area":"CODE","icon":"wallet","titleEn":"Priced","titleAr":"بسعر","textEn":"x","textAr":"س","hosted":false,"price":750,"selected":[],"recommended":[],"free":[],"active":true}""";
        String mine = JsonPath.<List<String>>read(ok(as(admin, post("/admin/service-packages"), priced)), "$[?(@.titleEn == 'Priced')].id").getFirst();
        mvc.perform(form("CUSTOM").param("packageId", mine)).andExpect(jsonPath("$.lines[0].en").value("My work")).andExpect(jsonPath("$.amountDue").value(750));
        as(admin, post("/admin/service-packages"), priced.replace("750", "-1")).andExpect(status().isBadRequest());
        ok(as(admin, delete("/admin/service-packages/" + mine)));
    }

    @Test
    void readyMadeServicesBringTheirOwnFreeExtras() throws Exception {
        String store = AdminTestSupport.<net.minidev.json.JSONArray>read(mvc.perform(get("/services")).andExpect(jsonPath("$.plans", hasSize(5))), "$.packages[?(@.titleEn == 'A store for your brand')].id").getFirst().toString();
        String id = read(mvc.perform(form("WEBSITE_HANDOVER").param("packageId", store).param("plan", "SMALL").param("extras", "ADMIN_PANEL", "SEO"))
                .andExpect(jsonPath("$.lines[*].egp").value(contains(440, 140, 0, 200.0)))
                .andExpect(jsonPath("$.lines[2].ar").value("تعدّل الموقع بنفسك")), "$.id");
        mvc.perform(get("/services/requests/" + id)).andExpect(jsonPath("$.packageAr").value("متجر للبراند بتاعك"));
        as(admin, get("/admin/today")).andExpect(jsonPath("$.waiting[0].subtitle").value("Wants “A store for your brand”"));
        mvc.perform(form("BUG_FIX").param("packageId", store)).andExpect(status().isBadRequest());
        mvc.perform(form("CUSTOM")).andExpect(status().isBadRequest());

        // The admin adds a service and an extra of their own.
        String service = """
                {"area":"BUSINESS","icon":"gear","titleEn":"Data entry","titleAr":"إدخال بيانات","textEn":"x","textAr":"س","hosted":false,"selected":[],"recommended":[],"free":[],"active":true}""";
        String mine = AdminTestSupport.<net.minidev.json.JSONArray>read(as(admin, post("/admin/service-packages"), service), "$[?(@.titleEn == 'Data entry')].id").getFirst().toString();
        mvc.perform(form("CUSTOM").param("packageId", mine)).andExpect(status().isCreated()).andExpect(jsonPath("$.lines", hasSize(0)));
        ok(as(admin, delete("/admin/service-packages/" + mine)));
        mvc.perform(form("CUSTOM").param("packageId", mine)).andExpect(status().isBadRequest());
        as(admin, get("/admin/trash")).andExpect(jsonPath("$.items[*].kind").value(hasItem("service-package")));

        String extra = """
                {"period":"ONCE","price":150,"currency":"EGP","active":true,"group":"FEATURES","nameEn":"Booking","nameAr":"حجز المواعيد","exampleAr":"مثال المحل","custom":true,"forHosting":false}""";
        String code = AdminTestSupport.<net.minidev.json.JSONArray>read(as(admin, post("/admin/service-extras"), extra), "$.extras[?(@.nameEn == 'Booking')].code").getFirst().toString();
        mvc.perform(form("WEBSITE_HANDOVER").param("plan", "SMALL").param("extras", code)).andExpect(jsonPath("$.lines[2].ar").value("حجز المواعيد"));
        mvc.perform(form("HOST_WEBSITE").param("plan", "SMALL").param("extras", code)).andExpect(jsonPath("$.lines", hasSize(2)));
        mvc.perform(get("/services")).andExpect(jsonPath("$.extras[?(@.nameEn == 'Booking')].exampleAr").value(contains("مثال المحل")))
                // Everything with advice has an example.
                .andExpect(jsonPath("$.extras[?(@.adviceAr && !@.exampleAr)]", hasSize(0)));
        jdbc.update("DELETE FROM service_extras WHERE custom");
    }

    @Test
    void contentComesInTheLanguageOfThePage(@Autowired Translations translations) throws Exception {
        // Other test classes start their own application, and the last one started is the one the serializers know.
        ReflectionTestUtils.setField(Translations.class, "instance", translations);
        ok(as(admin, post("/admin/courses"), "{\"title\":\"Java\",\"description\":\"From zero\",\"price\":0,\"status\":\"ACTIVE\"}"));
        as(admin, get("/admin/translations")).andExpect(jsonPath("$[?(@.text == 'Java')].to").value(contains("ar")));
        ok(as(admin, put("/admin/translations"), "{\"text\":\"From zero\",\"translation\":\"من الصفر\"}"));
        mvc.perform(get("/courses").header("Accept-Language", "ar")).andExpect(jsonPath("$[0].title").value("Java")).andExpect(jsonPath("$[0].description").value("من الصفر"));
        mvc.perform(get("/courses").header("Accept-Language", "en")).andExpect(jsonPath("$[0].description").value("From zero"));
        // The admin panel edits the original, whatever the browser's language.
        as(admin, get("/admin/courses").header("Accept-Language", "ar")).andExpect(content().string(containsString("From zero")));
        ok(as(admin, put("/admin/translations"), "{\"text\":\"From zero\",\"translation\":\"\"}"));
        mvc.perform(get("/courses").header("Accept-Language", "ar")).andExpect(jsonPath("$[0].description").value("From zero"));
    }

    @Test
    void aSignedInClientFindsTheirProjectsInTheAccount() throws Exception {
        String mona = register("Mona", "mona@tools.test");
        String id = read(mvc.perform(form("WEBSITE_HANDOVER", mona).param("plan", "SMALL")), "$.id");
        String visitors = read(mvc.perform(form("BUG_FIX")), "$.id");
        jdbc.update("UPDATE service_requests SET student_id = NULL WHERE id = ?::uuid", visitors); // sent before an account was needed
        ok(as(admin, put("/admin/service-requests/" + id), "{\"status\":\"CONTACTED\",\"amountDue\":580,\"included\":\"Three pages\"}"));

        as(mona, get("/services/mine")).andExpect(jsonPath("$[*].id").value(contains(id)))
                .andExpect(jsonPath("$[0].toAgree").value(true)).andExpect(jsonPath("$[0].amountDue").isEmpty());
        ok(mvc.perform(post("/services/requests/" + id + "/agree")));
        as(mona, get("/services/mine")).andExpect(jsonPath("$[0].toAgree").value(false)).andExpect(jsonPath("$[0].amountDue").value(580));
        as(register("Omar", "omar@tools.test"), get("/services/mine")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/services/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/services/requests/" + id)).andExpect(jsonPath("$.inAccount").value(true));
        mvc.perform(get("/services/requests/" + visitors)).andExpect(jsonPath("$.inAccount").value(false));

        // Without the account, the link still works.
        jdbc.update("DELETE FROM users WHERE email = 'mona@tools.test'");
        mvc.perform(get("/services/requests/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.inAccount").value(false));
    }

    @Test
    void clientsFollowTheWorkStepByStep() throws Exception {
        String id = read(mvc.perform(form("BUG_FIX")), "$.id");
        String request = "/admin/service-requests/" + id;
        String project = "/services/requests/" + id;
        mvc.perform(get(project)).andExpect(jsonPath("$.updates", hasSize(0))).andExpect(jsonPath("$.plannedUpdates").value(10)).andExpect(jsonPath("$.onHold").value(false));

        ok(as(admin, put(request), "{\"status\":\"IN_PROGRESS\",\"plannedUpdates\":6}"));
        ok(as(admin, post(request + "/updates"), "{\"text\":\" Database is made and hosted \"}"));
        String second = read(as(admin, post(request + "/updates"), "{\"text\":\"Sign in works\"}").andExpect(jsonPath("$[*].text").value(contains("Sign in works", "Database is made and hosted"))), "$[0].id");
        mvc.perform(get(project)).andExpect(jsonPath("$.updates[*].text").value(contains("Sign in works", "Database is made and hosted"))).andExpect(jsonPath("$.plannedUpdates").value(6));

        ok(as(admin, put(request + "/updates/" + second), "{\"text\":\"Signing in works\"}"));
        mvc.perform(get(project)).andExpect(jsonPath("$.updates[0].text").value("Signing in works"));
        String other = read(mvc.perform(form("BUG_FIX")), "$.id");
        as(admin, put("/admin/service-requests/" + other + "/updates/" + second), "{\"text\":\"x\"}").andExpect(status().isNotFound());
        as(admin, delete("/admin/service-requests/" + other + "/updates/" + second)).andExpect(status().isNotFound());
        ok(as(admin, delete(request + "/updates/" + second)));
        mvc.perform(get(project)).andExpect(jsonPath("$.updates", hasSize(1)));
        as(admin, post(request + "/updates"), "{\"text\":\" \"}").andExpect(status().isBadRequest());
        mvc.perform(json(request + "/updates", "{\"text\":\"x\"}")).andExpect(status().isUnauthorized());

        // On hold keeps the step it was at. What an older admin tab doesn't send stays as it was.
        ok(as(admin, put(request), "{\"status\":\"IN_PROGRESS\",\"onHold\":true,\"holdReason\":\"Waiting for the domain\"}"));
        mvc.perform(get(project)).andExpect(jsonPath("$.onHold").value(true)).andExpect(jsonPath("$.holdReason").value("Waiting for the domain"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS")).andExpect(jsonPath("$.plannedUpdates").value(6));
        ok(as(admin, put(request), "{\"status\":\"REVIEW\"}"));
        mvc.perform(get(project)).andExpect(jsonPath("$.onHold").value(true));
        as(admin, put(request), "{\"status\":\"REVIEW\",\"plannedUpdates\":1}").andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheAdminSeesThatAProjectIsLate() throws Exception {
        String id = read(mvc.perform(form("BUG_FIX")), "$.id");
        String request = "/admin/service-requests/" + id;
        String body = "{\"status\":\"%s\",\"deliveryDate\":\"%s\",\"onHold\":%s}";
        as(admin, put(request), body.formatted("IN_PROGRESS", "2026-01-01", false)).andExpect(jsonPath("$.late").value(true));
        as(admin, put(request), body.formatted("IN_PROGRESS", "2026-01-01", true)).andExpect(jsonPath("$.late").value(false));
        as(admin, put(request), body.formatted("DONE", "2026-01-01", false)).andExpect(jsonPath("$.late").value(false));
        as(admin, put(request), body.formatted("IN_PROGRESS", "2999-01-01", false)).andExpect(jsonPath("$.late").value(false));
        mvc.perform(get("/services/requests/" + id)).andExpect(jsonPath("$.late").doesNotExist());
    }

    @Test
    void theClientSeesThePaymentBeforeItOpens() throws Exception {
        String id = read(mvc.perform(form("WEBSITE_HANDOVER").param("plan", "SMALL")), "$.id");
        String project = "/services/requests/" + id;
        mvc.perform(get(project)).andExpect(jsonPath("$.payment").value("LOCKED")).andExpect(jsonPath("$.lockedAmount").value(580));
        ok(as(admin, put("/admin/service-requests/" + id), "{\"status\":\"CONTACTED\",\"amountDue\":580,\"included\":\"Three pages\"}"));
        mvc.perform(get(project)).andExpect(jsonPath("$.payment").value("LOCKED"));
        ok(mvc.perform(post(project + "/agree")));
        mvc.perform(get(project)).andExpect(jsonPath("$.payment").value("OPEN")).andExpect(jsonPath("$.lockedAmount").isEmpty());

        // The price of a bug comes later, so the amount is still open. Free things have nothing to lock.
        id = read(mvc.perform(form("BUG_FIX")), "$.id");
        mvc.perform(get("/services/requests/" + id)).andExpect(jsonPath("$.payment").value("LOCKED")).andExpect(jsonPath("$.lockedAmount").isEmpty());
        for (String free : List.of("WEBSITE_CODE", "HOST_FRONTEND")) {
            id = read(mvc.perform(form(free)), "$.id");
            mvc.perform(get("/services/requests/" + id)).andExpect(jsonPath("$.payment").value("NONE"));
        }
        // Until I ask for something after all.
        ok(as(admin, put("/admin/service-requests/" + id), "{\"status\":\"CONTACTED\",\"amountDue\":100}"));
        mvc.perform(get("/services/requests/" + id)).andExpect(jsonPath("$.payment").value("LOCKED")).andExpect(jsonPath("$.lockedAmount").value(100));
    }

    @Test
    void templatesAreSavedOnceAndUsedEverywhere() throws Exception {
        jdbc.update("DELETE FROM client_templates");
        String url = "/admin/client-templates";
        String id = read(as(admin, post(url), "{\"box\":\"included\",\"name\":\" Store \",\"text\":\"Ten products\"}").andExpect(jsonPath("$[0].name").value("Store")), "$[0].id");
        ok(as(admin, post(url), "{\"box\":\"message\",\"name\":\"Hello\",\"text\":\"Hi\"}"));
        as(admin, put(url + "/" + id), "{\"box\":\"included\",\"name\":\"Store\",\"text\":\"Twenty products\"}")
                .andExpect(jsonPath("$[*].name").value(contains("Hello", "Store"))).andExpect(jsonPath("$[1].text").value("Twenty products"));
        // The one you use most comes first.
        as(admin, post(url + "/" + id + "/use")).andExpect(jsonPath("$[*].name").value(contains("Store", "Hello"))).andExpect(jsonPath("$[0].uses").value(1));
        mvc.perform(post(url + "/" + id + "/use")).andExpect(status().isUnauthorized());
        as(admin, post(url), "{\"box\":\"message\",\"name\":\"Empty\",\"text\":\" \"}").andExpect(status().isBadRequest());
        as(admin, delete(url + "/" + id)).andExpect(jsonPath("$", hasSize(1)));
        as(admin, put(url + "/" + id), "{\"box\":\"included\",\"name\":\"Store\",\"text\":\"x\"}").andExpect(status().isNotFound());
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    private static MockMultipartHttpServletRequestBuilder message(String url, String body) {
        MockMultipartHttpServletRequestBuilder request = multipart(url);
        request.param("body", body);
        return request;
    }

    @Test
    void strangersCannotFillTheDisk() throws Exception {
        jdbc.update("""
                INSERT INTO service_requests (id, service, full_name, phone, email, description, status, created_at)
                SELECT gen_random_uuid(), 'BUG_FIX', 'x', 'x', 'x', 'x', 'NEW', now() FROM generate_series(1, 40)""");
        mvc.perform(form("BUG_FIX")).andExpect(status().isTooManyRequests());
    }

    private static final List<List<String>> FIELDS = List.of(List.of("fullName", "منى أحمد"), List.of("phone", "٠١٠ ١٢٣٤ ٥٦٧٨"),
            List.of("email", "mona@example.com"), List.of("description", "A shop for handmade bags"), List.of("sampleUrl", "https://claude.ai/design/1"));

    private MockMultipartHttpServletRequestBuilder form(String service) {
        return form(service, client);
    }

    private static MockMultipartHttpServletRequestBuilder form(String service, String account) {
        MockMultipartHttpServletRequestBuilder request = multipart("/services/requests");
        request.header("Authorization", "Bearer " + account);
        request.param("service", service);
        for (List<String> field : FIELDS) request.param(field.get(0), field.get(1));
        return request;
    }

    private static MockMultipartFile html() {
        return new MockMultipartFile("files", "design.html", "text/html", "<h1>Shop</h1>".getBytes());
    }
}
