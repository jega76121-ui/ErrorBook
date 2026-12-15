package com.errorbook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end API tests against a real (temporary) SQLite file. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorBookApiTests {

    private static final Path TEST_DB_DIR = Path.of("target", "test-db");

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    @BeforeAll
    static void cleanDatabase() throws IOException {
        // Runs before the Spring context starts, so every test run begins with a fresh database file.
        if (Files.isDirectory(TEST_DB_DIR)) {
            try (var files = Files.list(TEST_DB_DIR)) {
                for (Path p : (Iterable<Path>) files::iterator) {
                    Files.deleteIfExists(p);
                }
            }
        }
    }

    private MockHttpSession loginAsAdmin() throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Test-Passw0rd!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private String errorJson(String title, long languageId, long categoryId) throws Exception {
        return json.writeValueAsString(Map.of(
                "title", title,
                "errorMessage", "Something went wrong",
                "keywords", "test, sample",
                "description", "A test description",
                "commonCauses", "Cause one\nCause two",
                "explanation", "Because of reasons",
                "solutionSteps", "Step one\nStep two",
                "correctedCode", "int x = 1;",
                "languageId", languageId,
                "categoryId", categoryId));
    }

    private long firstId(String url) throws Exception {
        String body = mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode root = json.readTree(body);
        return (root.isArray() ? root.get(0) : root.get("content").get(0)).get("id").asLong();
    }

    @Test
    void sampleDataIsLoadedAndPublicListingWorks() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/languages")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(8)));
        mvc.perform(get("/api/categories")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(8)));
        mvc.perform(get("/api/errors?size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(21)))
                .andExpect(jsonPath("$.totalPages", greaterThanOrEqualTo(5)));
    }

    @Test
    void searchFilterAndSortWork() throws Exception {
        mvc.perform(get("/api/errors?q=nullpointer")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("NullPointerException"));
        mvc.perform(get("/api/errors/search?q=segmentation")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
        long javaId = firstId("/api/languages");
        mvc.perform(get("/api/errors?languageId=" + javaId + "&size=50")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].languageName").exists());
        mvc.perform(get("/api/errors?sort=title&size=2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
        mvc.perform(get("/api/errors?q=%25_%25")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void detailsShowAllFieldsAndCountViews() throws Exception {
        long id = firstId("/api/errors?q=NullPointerException");
        mvc.perform(get("/api/errors/" + id + "?track=false")).andExpect(status().isOk())
                .andExpect(jsonPath("$.correctedCode").isNotEmpty())
                .andExpect(jsonPath("$.relatedErrors", hasSize(2)));
        long before = json.readTree(mvc.perform(get("/api/errors/" + id + "?track=false")).andReturn().getResponse().getContentAsString())
                .get("viewCount").asLong();
        mvc.perform(get("/api/errors/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCount").value(before + 1));
        mvc.perform(get("/api/errors/999999")).andExpect(status().isNotFound());
    }

    @Test
    void writesRequireAdminLogin() throws Exception {
        mvc.perform(post("/api/errors").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/errors/1").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/categories").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\"}"))
                .andExpect(status().isUnauthorized());
        // without a CSRF token the request is rejected as well
        mvc.perform(delete("/api/errors/1")).andExpect(status().isForbidden());
    }

    @Test
    void loginRejectsWrongPasswordAndLogoutWorks() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        MockHttpSession session = loginAsAdmin();
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.authenticated").value(true));
        mvc.perform(post("/api/auth/logout").with(csrf()).session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void adminCanAddEditAndDeleteAnError() throws Exception {
        MockHttpSession session = loginAsAdmin();
        long languageId = firstId("/api/languages");
        long categoryId = firstId("/api/categories");

        MvcResult created = mvc.perform(post("/api/errors").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(errorJson("My new error", languageId, categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("My new error"))
                .andReturn();
        long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/errors?q=my new error")).andExpect(jsonPath("$.content", hasSize(1)));

        mvc.perform(put("/api/errors/" + id).with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(errorJson("My edited error", languageId, categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("My edited error"));
        mvc.perform(get("/api/errors/" + id + "?track=false")).andExpect(jsonPath("$.title").value("My edited error"));

        mvc.perform(delete("/api/errors/" + id).with(csrf()).session(session)).andExpect(status().isNoContent());
        mvc.perform(get("/api/errors/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void validationErrorsAreReportedPerField() throws Exception {
        MockHttpSession session = loginAsAdmin();
        mvc.perform(post("/api/errors").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.languageId").exists());
    }

    @Test
    void categoriesAndLanguagesCrudWithProtection() throws Exception {
        MockHttpSession session = loginAsAdmin();
        MvcResult created = mvc.perform(post("/api/categories").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Test Category\",\"icon\":\"bi-bug\"}"))
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/categories").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"test category\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/categories/" + id).with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Renamed Category\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renamed Category"));
        mvc.perform(delete("/api/categories/" + id).with(csrf()).session(session)).andExpect(status().isNoContent());

        // a language that still has errors cannot be deleted
        long usedLanguage = firstId("/api/languages");
        mvc.perform(delete("/api/languages/" + usedLanguage).with(csrf()).session(session)).andExpect(status().isConflict());

        MvcResult lang = mvc.perform(post("/api/languages").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Rust\",\"color\":\"#b7410e\",\"highlightAlias\":\"rust\"}"))
                .andExpect(status().isCreated()).andReturn();
        long langId = json.readTree(lang.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(delete("/api/languages/" + langId).with(csrf()).session(session)).andExpect(status().isNoContent());
    }

    @Test
    void dashboardStatisticsAreAvailable() throws Exception {
        mvc.perform(get("/api/dashboard/statistics")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalErrors", greaterThanOrEqualTo(21)))
                .andExpect(jsonPath("$.errorsByLanguage", hasSize(8)))
                .andExpect(jsonPath("$.recentErrors", hasSize(5)));
    }

    @Test
    void adminPageRequiresLogin() throws Exception {
        mvc.perform(get("/admin.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login.html")).andExpect(status().isOk());
        mvc.perform(get("/")).andExpect(status().isOk());
    }
}
