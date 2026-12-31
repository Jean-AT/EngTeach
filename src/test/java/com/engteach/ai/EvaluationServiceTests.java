package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.engteach.system.ObservabilityMetrics;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpTimeoutException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

class EvaluationServiceTests {
    private static final String VALID =
            """
            {"schemaVersion":"evaluation-result-v1","grammar":{"value":4,"rationale":"Clear tense"},
            "clarity":{"value":3,"rationale":"Clear plan"},"relevance":{"value":2,"rationale":"Add context"},
            "technicalCommunication":{"value":3,"rationale":"Specific rollback"},"strengths":["Clear rollback"],
            "improvements":["Add detail"],"improvedAnswer":"I rolled back the release to restore service.",
            "pronunciation":{"evaluated":false,"score":null,"note":"Not evaluated"}}
            """;
    private final AiProvider provider = mock(AiProvider.class);
    private final EvaluationService service = new EvaluationService(
            provider,
            new EvaluationPromptTemplate(),
            new AiUsageMetrics(),
            new ObservabilityMetrics(),
            new ObjectMapper(),
            2);

    @Test
    void storesActualModelScoresAndNotesWithoutScoringPronunciation() {
        when(provider.isConfigured()).thenReturn(true);
        when(provider.complete(any())).thenReturn(new AiProviderResult(VALID, "fake"));
        var outcome = service.evaluate(request("attempt-a"));
        assertThat(outcome.failure()).isNull();
        assertThat(outcome.result().grammar().value()).isEqualTo(4);
        assertThat(outcome.result().relevance().value()).isEqualTo(2);
        assertThat(outcome.result().improvedAnswer()).contains("rolled back");
        assertThat(outcome.notes().checkpoints()).containsExactly("Describe the challenge");
        assertThat(outcome.evaluatedDimensions()).contains(EvaluationService.EvaluationDimension.GRAMMAR);
        assertThat(outcome.unavailableDimensions())
                .containsExactly(EvaluationService.EvaluationDimension.PRONUNCIATION);
        assertThat(outcome.trace())
                .isEqualTo(new EvaluationService.EvaluationTrace(
                        EvaluationRubric.SCHEMA_VERSION, EvaluationPromptTemplate.VERSION, "fake"));
        service.evaluate(request("attempt-a"));
        service.evaluate(request("another-learner-attempt"));
        verify(provider, times(2)).complete(any());
    }

    @Test
    void invalidCompletionCanBeRetriedWithoutReusingAnInvalidAnswer() {
        when(provider.isConfigured()).thenReturn(true);
        when(provider.complete(any()))
                .thenReturn(new AiProviderResult(VALID + " trailing text", "fake"))
                .thenReturn(new AiProviderResult(VALID, "fake"));
        var outcome = service.evaluate(request("attempt"));
        assertThat(outcome.status()).isEqualTo(EvaluationService.EvaluationStatus.RETRYABLE_AI_UNAVAILABLE);
        assertThat(outcome.failure()).isEqualTo(EvaluationFailure.INVALID_RESPONSE);
        assertThat(outcome.result()).isNull();
        assertThat(outcome.notes().improvements()).contains("Include an observable result.");
        assertThat(service.evaluate(request("attempt")).result()).isNotNull();
    }

    @Test
    void aSingleAllowedAttemptReportsNestedTimeoutAndLeavesRetryToTheLearner() {
        when(provider.isConfigured()).thenReturn(true);
        when(provider.complete(any()))
                .thenThrow(new ResourceAccessException("provider details", new HttpTimeoutException("timeout")))
                .thenReturn(new AiProviderResult(VALID, "fake"));
        var pilot = new EvaluationService(
                provider,
                new EvaluationPromptTemplate(),
                new AiUsageMetrics(),
                new ObservabilityMetrics(),
                new ObjectMapper(),
                1);
        var timedOut = pilot.evaluate(request("attempt"));
        assertThat(timedOut.failure()).isEqualTo(EvaluationFailure.TIMEOUT);
        assertThat(timedOut.result()).isNull();
        verify(provider).complete(any());
        var retry = pilot.evaluate(request("attempt"));
        assertThat(retry.status()).isEqualTo(EvaluationService.EvaluationStatus.COMPLETE);
        assertThat(retry.failure()).isNull();
        verify(provider, times(2)).complete(any());
    }

    @ParameterizedTest
    @CsvSource({"401, AUTHENTICATION", "403, ACCESS_DENIED", "404, MODEL_UNAVAILABLE", "429, RATE_LIMIT"})
    void providerErrorsUseSafeCategoriesWithoutExposingMessages(int code, EvaluationFailure reason) throws Exception {
        when(provider.isConfigured()).thenReturn(true);
        when(provider.complete(any()))
                .thenThrow(new HttpClientErrorException(HttpStatus.valueOf(code), "private details"));
        var outcome = service.evaluate(request("attempt"));
        assertThat(outcome.failure()).isEqualTo(reason);
        assertThat(new ObjectMapper().writeValueAsString(outcome)).doesNotContain("private details");
        verify(provider).complete(any());
    }

    @Test
    void unconfiguredProviderUsesOnlyObservableSignalsAndNeverSendsText() {
        var outcome = service.evaluate(request("attempt"));
        assertThat(outcome.status()).isEqualTo(EvaluationService.EvaluationStatus.AI_NOT_CONFIGURED);
        assertThat(outcome.failure()).isNull();
        assertThat(outcome.notes().fillerPhrases()).containsExactly("um");
        assertThat(outcome.notes().hasStructure()).isTrue();
        assertThat(outcome.notes().improvements()).anyMatch(line -> line.contains("um"));
        assertThat(outcome.result()).isNull();
        assertThat(outcome.evaluatedDimensions()).containsExactly(EvaluationService.EvaluationDimension.TEXT_SIGNALS);
        verify(provider, never()).complete(any());
    }

    private EvaluationService.EvaluationRequest request(String attemptId) {
        var input = new EvaluationPromptTemplate.EvaluationInput(
                "BEHAVIORAL",
                "Backend Engineer",
                "medium",
                "Tell me about a challenge.",
                List.of("Describe the challenge"),
                "Backend Engineer",
                "mid",
                "B2",
                "First, um, I summarized the incident. Then I described our rollback plan.");
        return new EvaluationService.EvaluationRequest(attemptId, input, "Include an observable result.", 512);
    }
}
