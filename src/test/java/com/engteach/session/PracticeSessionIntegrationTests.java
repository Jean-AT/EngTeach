package com.engteach.session;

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
class PracticeSessionIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LearnerTokenService tokenService;

    @Test
    void learnerCanCreateReadCompleteAndCannotTransitionAgain() throws Exception {
        String token = tokenService.issueToken("session-learner-1");
        MvcResult created = mockMvc.perform(withBearer(post("/api/v1/sessions"), token)
                        .content("{\"questionId\":\"q-java-solid\",\"practiceMode\":\"TYPED\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.attemptCount").value(0))
                .andReturn();
        String sessionId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(created.getResponse().getContentAsString(), String.class);

        mockMvc.perform(withBearer(get("/api/v1/sessions/" + sessionId), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learnerId").value("session-learner-1"));

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/complete"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/abandon"), token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOMAIN_CONFLICT"));

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/retries"), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.attemptNumber").value(2))
                .andExpect(jsonPath("$.parentSessionId").value(sessionId));
    }

    @Test
    void learnerCannotReadAnotherLearnersSessionAndCanAbandonOwnSession() throws Exception {
        String ownerToken = tokenService.issueToken("session-owner");
        String otherToken = tokenService.issueToken("session-other");
        MvcResult created = mockMvc.perform(withBearer(post("/api/v1/sessions"), ownerToken)
                        .content("{\"questionId\":\"q-react-state\",\"practiceMode\":\"BOTH\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String sessionId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(created.getResponse().getContentAsString(), String.class);

        mockMvc.perform(withBearer(get("/api/v1/sessions/" + sessionId), otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/abandon"), ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ABANDONED"))
                .andExpect(jsonPath("$.abandonedAt").isNotEmpty());
    }

    @Test
    void typedAnswerIsValidatedAndDuplicateSubmissionIsRejected() throws Exception {
        String token = tokenService.issueToken("answer-learner");
        MvcResult created = mockMvc.perform(withBearer(post("/api/v1/sessions"), token)
                        .content("{\"questionId\":\"q-java-solid\",\"practiceMode\":\"TYPED\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String sessionId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(created.getResponse().getContentAsString(), String.class);
        String answer = "Dependency inversion puts policy behind abstractions so it can be tested independently.";

        for (String invalid : java.util.List.of(
                "{\"text\":\"       short                 \"}",
                "{\"text\":\"" + answer + "\",\"practiceMode\":\"BOTH\"}",
                "{\"text\":\"" + answer + "\",\"practiceMode\":\"TYPED\",\"durationMillis\":3000}",
                "{\"text\":\"" + answer + "\",\"practiceMode\":\"VOICE\",\"durationMillis\":60001}")) {
            mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/answers"), token)
                            .content(invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/answers"), token)
                        .content("{\"text\":\"too short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/answers"), token)
                        .content("{\"text\":\"" + answer + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluationStatus").value("PENDING"));
        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/answers"), token)
                        .content("{\"text\":\"" + answer + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOMAIN_CONFLICT"));
    }

    @Test
    void retryHistoryPreservesOriginalAttemptAndIsLearnerScoped() throws Exception {
        String ownerToken = tokenService.issueToken("history-owner");
        String otherToken = tokenService.issueToken("history-other");
        MvcResult created = mockMvc.perform(withBearer(post("/api/v1/sessions"), ownerToken)
                        .content("{\"questionId\":\"q-java-solid\",\"practiceMode\":\"TYPED\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String sessionId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(created.getResponse().getContentAsString(), String.class);
        String answer = "Dependency inversion keeps policy independent from implementation details.";

        mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/answers"), ownerToken)
                        .content("{\"text\":\"" + answer + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rubricVersion").value("evaluation-result-v1"));
        MvcResult retry = mockMvc.perform(withBearer(post("/api/v1/sessions/" + sessionId + "/retries"), ownerToken))
                .andExpect(status().isCreated())
                .andReturn();
        String retryId = new JsonPathExpectationsHelper("$.sessionId")
                .evaluateJsonPath(retry.getResponse().getContentAsString(), String.class);
        mockMvc.perform(withBearer(post("/api/v1/sessions/" + retryId + "/answers"), ownerToken)
                        .content("{\"text\":\"" + answer
                                + " with a measured result.\",\"practiceMode\":\"VOICE\",\"durationMillis\":13000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.practiceMode").value("VOICE"))
                .andExpect(jsonPath("$.durationMillis").value(13000))
                .andExpect(jsonPath("$.parentSessionId").value(sessionId));

        mockMvc.perform(withBearer(get("/api/v1/sessions/" + retryId + "/history"), ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(2)))
                .andExpect(jsonPath("$[0].answerText").value(answer));
        mockMvc.perform(withBearer(get("/api/v1/sessions/" + retryId + "/history"), otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private MockHttpServletRequestBuilder withBearer(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token).contentType("application/json");
    }
}
