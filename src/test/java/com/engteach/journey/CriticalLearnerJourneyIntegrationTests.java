package com.engteach.journey;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.engteach.identity.LearnerTokenService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.JsonPathExpectationsHelper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest(properties = "ENGTEACH_IDENTITY_SECRET=test-identity-secret")
@AutoConfigureMockMvc
class CriticalLearnerJourneyIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LearnerTokenService tokenService;

    @Test
    void learnerCanCompleteTheCriticalJourneyWithProductionLikePersistence() throws Exception {
        String learnerToken = tokenService.issueToken("journey-learner");
        String otherToken = tokenService.issueToken("journey-other");
        String profile = "{\"careerRole\":\"BACKEND_ENGINEER\",\"seniority\":\"MID\","
                + "\"technologies\":[\"Java\"],\"englishLevel\":\"B2\","
                + "\"goals\":\"Explain design decisions clearly\",\"preferredPracticeMode\":\"TYPED\"}";
        mockMvc.perform(withBearer(post("/api/v1/learner/profile"), learnerToken)
                        .content(profile))
                .andExpect(status().isCreated());

        mockMvc.perform(withBearer(get("/api/v1/questions?q=solid"), learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        MvcResult created = mockMvc.perform(withBearer(post("/api/v1/sessions"), learnerToken)
                        .content("{\"questionId\":\"q-java-solid\",\"practiceMode\":\"TYPED\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String sessionId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(created.getResponse().getContentAsString(), String.class);
        String answer = "Dependency inversion keeps policy independent from implementation details.";

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/answers"), learnerToken)
                        .content("{\"text\":\"" + answer + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationStatus").value("PENDING"));
        MvcResult retry = mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/retries"), learnerToken))
                .andExpect(status().isCreated())
                .andReturn();
        String retryId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(retry.getResponse().getContentAsString(), String.class);

        mockMvc.perform(withBearer(get("/api/v1/sessions/" + retryId + "/history"), learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)));
        mockMvc.perform(withBearer(get("/api/v1/sessions/" + retryId + "/history"), otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private MockHttpServletRequestBuilder withBearer(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token).contentType("application/json");
    }
}
