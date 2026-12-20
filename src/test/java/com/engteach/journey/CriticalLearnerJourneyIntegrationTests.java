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
@SpringBootTest(properties = {"ENGTEACH_IDENTITY_SECRET=test-identity-secret", "engteach.nvidia.api-key="})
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
        String feedbackPath = "/api/v1/sessions/" + sessionId + "/feedback";
        mockMvc.perform(withBearer(get(feedbackPath), learnerToken))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.evaluationStatus").value("PENDING"));
        mockMvc.perform(withBearer(get(feedbackPath), otherToken)).andExpect(status().isNotFound());
        mockMvc.perform(withBearer(post(feedbackPath), otherToken)).andExpect(status().isNotFound());
        var evaluated = mockMvc.perform(withBearer(post(feedbackPath), learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.questionPrompt").value("Explain dependency inversion and give a Java example."))
                .andExpect(
                        jsonPath("$.evaluationResultJson", org.hamcrest.Matchers.containsString("AI_NOT_CONFIGURED")))
                .andExpect(
                        jsonPath("$.evaluationResultJson", org.hamcrest.Matchers.containsString("Mention testability")))
                .andReturn();
        mockMvc.perform(withBearer(get(feedbackPath), learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationResultJson").isNotEmpty());
        mockMvc.perform(withBearer(post(feedbackPath), learnerToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .json(evaluated.getResponse().getContentAsString()));
        mockMvc.perform(withBearer(get("/api/v1/sessions/" + sessionId), learnerToken))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());
        mockMvc.perform(withBearer(get("/api/v1/sessions/history"), otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(withBearer(get("/api/v1/sessions/history"), learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].answerText").value(answer))
                .andExpect(jsonPath("$[0].evaluationResultJson").isNotEmpty());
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
