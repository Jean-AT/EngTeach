package com.engteach.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.engteach.ai.AiProviderRequest;
import com.engteach.ai.AiProviderResult;
import com.engteach.ai.NvidiaProviderClient;
import com.engteach.profile.PracticeMode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@Tag("integration")
@ActiveProfiles("dev")
@SpringBootTest
class PracticeFeedbackIntegrationTests {
    @MockitoBean
    private NvidiaProviderClient provider;

    @Autowired
    private PracticeSessionService sessions;

    @Autowired
    private PracticeFeedbackService feedback;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void anExplicitRetryUpgradesLocalNotesWithoutDuplicateSubmissionsOrChangingAPreviousSuccess() throws Exception {
        String valid =
                """
                {"schemaVersion":"evaluation-result-v1","grammar":{"value":4,"rationale":"Correct tense"},
                "clarity":{"value":2,"rationale":"Explain the interface"},"relevance":{"value":3,"rationale":"On topic"},
                "technicalCommunication":{"value":3,"rationale":"Name the dependency"},
                "strengths":["You described a test seam."],"improvements":["Name the interface."],
                "improvedAnswer":"A Java repository interface allows a test double.",
                "pronunciation":{"evaluated":false,"score":null,"note":"Not evaluated"}}
                """;
        when(provider.isConfigured()).thenReturn(true);
        when(provider.complete(any()))
                .thenReturn(
                        new AiProviderResult("malformed reply", "test-model"),
                        new AiProviderResult(valid, "test-model"));
        String learner = "feedback-practice-learner";
        String text = "I used an interface because it made testing easier.";
        String id = sessions.create(learner, "q-java-solid", PracticeMode.VOICE).sessionId();
        var original = sessions.submitAnswer(learner, id, new AnswerRequest(text, PracticeMode.VOICE, 5500));
        var local = feedback.evaluate(learner, id, false);
        assertThat(local.evaluationResultJson())
                .contains("RETRYABLE_AI_UNAVAILABLE", "checkpoints")
                .doesNotContain("malformed reply");
        assertThat(feedback.evaluate(learner, id, false).evaluationResultJson())
                .isEqualTo(local.evaluationResultJson());
        var completed = sessions.get(learner, id).completedAt();
        var upgraded = feedback.evaluate(learner, id, true);
        var outcome = mapper.readTree(upgraded.evaluationResultJson());
        assertThat(upgraded.attemptId()).isEqualTo(original.attemptId());
        assertThat(outcome.at("/result/clarity/value").asInt()).isEqualTo(2);
        assertThat(outcome.at("/result/grammar/value").asInt()).isEqualTo(4);
        assertThat(outcome.at("/trace/modelVersion").asText()).isEqualTo("test-model");
        assertThat(outcome.at("/result/pronunciation/evaluated").asBoolean()).isFalse();
        assertThat(feedback.evaluate(learner, id, true).evaluationResultJson())
                .isEqualTo(upgraded.evaluationResultJson());
        assertThat(sessions.history(learner)).hasSize(1);
        assertThat(sessions.get(learner, id).completedAt()).isEqualTo(completed);
        var request = ArgumentCaptor.forClass(AiProviderRequest.class);
        verify(provider, times(2)).complete(request.capture());
        assertThat(request.getValue().userContent())
                .contains(text, "Mention testability")
                .doesNotContain(learner, id);
    }
}
