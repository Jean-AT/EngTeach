package com.engteach.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.engteach.identity.LearnerTokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=test-identity-secret")
@AutoConfigureMockMvc
class LearnerProfileIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LearnerTokenService tokenService;

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    private String token;

    @BeforeEach
    void setUp() {
        token = tokenService.issueToken("learner-profile-42");
    }

    @Test
    void learnerCanCreateReadAndUpdateProfile() throws Exception {
        String initial =
                """
                {
                  "careerRole": "BACKEND_ENGINEER",
                  "seniority": "MID",
                  "technologies": ["Java", "Spring"],
                  "englishLevel": "B2",
                  "goals": "Communicate architecture decisions clearly",
                  "preferredPracticeMode": "TYPED"
                }
                """;
        mockMvc.perform(withBearer(post("/api/v1/learner/profile"), initial))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.learnerId").value("learner-profile-42"));

        mockMvc.perform(withBearer(get("/api/v1/learner/profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.technologies[0]").value("Java"));

        String updated = initial.replace("\"TYPED\"", "\"VOICE\"");
        mockMvc.perform(withBearer(put("/api/v1/learner/profile"), updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredPracticeMode").value("VOICE"));
    }

    @Test
    void newRepositoryReadsSavedProfileAndDuplicateCreationDoesNotOverwriteIt() throws Exception {
        String profile =
                """
                {"careerRole":"BACKEND_ENGINEER","seniority":"MID","technologies":["Java","Spring, Boot","C++"],
                 "englishLevel":"B2","goals":"Explain systems","preferredPracticeMode":"BOTH"}
                """;
        token = tokenService.issueToken("persistent-profile");
        mockMvc.perform(withBearer(post("/api/v1/learner/profile"), profile)).andExpect(status().isCreated());
        mockMvc.perform(withBearer(post("/api/v1/learner/profile"), profile.replace("BOTH", "VOICE")))
                .andExpect(status().isConflict());
        var stored = new JdbcLearnerProfileRepository(jdbc, new ObjectMapper())
                .findByLearnerId("persistent-profile")
                .orElseThrow();
        assertThat(stored.technologies()).isEqualTo(List.of("Java", "Spring, Boot", "C++"));
        assertThat(stored.preferredPracticeMode()).isEqualTo(PracticeMode.BOTH);
    }

    @Test
    void invalidControlledValuesReturnActionableValidationErrors() throws Exception {
        String invalid =
                """
                {
                  "careerRole": "astronaut",
                  "seniority": "MID",
                  "technologies": [],
                  "englishLevel": "B2",
                  "goals": "",
                  "preferredPracticeMode": "TYPED"
                }
                """;
        mockMvc.perform(withBearer(post("/api/v1/learner/profile"), invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.violations").isNotEmpty());
    }

    @Test
    void combinedPracticePreferenceIsSavedAndAvailableOnReturn() throws Exception {
        token = tokenService.issueToken("learner-profile-both");
        String profile =
                """
                {
                  "careerRole": "FULLSTACK_ENGINEER",
                  "seniority": "SENIOR",
                  "technologies": ["Java", "React"],
                  "englishLevel": "C1",
                  "goals": "Lead technical discussions",
                  "preferredPracticeMode": "BOTH"
                }
                """;
        mockMvc.perform(withBearer(post("/api/v1/learner/profile"), profile)).andExpect(status().isCreated());

        mockMvc.perform(withBearer(get("/api/v1/learner/profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredPracticeMode").value("BOTH"));
    }

    private MockHttpServletRequestBuilder withBearer(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token).contentType("application/json");
    }

    private MockHttpServletRequestBuilder withBearer(MockHttpServletRequestBuilder request, String body) {
        return withBearer(request).content(body);
    }
}
