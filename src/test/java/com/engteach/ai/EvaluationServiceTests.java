package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class EvaluationServiceTests {

    @Test
    void orchestratesDeterministicAndProviderEvaluationWithTraceability() {
        EvaluationService service =
                new EvaluationService(new FakeAiProvider("model feedback"), new EvaluationPromptTemplate());
        EvaluationPromptTemplate.EvaluationInput input = new EvaluationPromptTemplate.EvaluationInput(
                "behavioral",
                "Backend Engineer",
                "medium",
                "Tell me about a challenge.",
                List.of("clarity"),
                "Backend Engineer",
                "mid",
                "B2",
                "I resolved the incident with a clear rollback plan.");

        EvaluationService.EvaluationOutcome outcome =
                service.evaluate(new EvaluationService.EvaluationRequest(input, input.answer(), 256));

        assertThat(outcome.result().schemaVersion()).isEqualTo(EvaluationRubric.SCHEMA_VERSION);
        assertThat(outcome.evaluatedDimensions())
                .contains(EvaluationService.EvaluationDimension.GRAMMAR)
                .doesNotContain(EvaluationService.EvaluationDimension.PRONUNCIATION);
        assertThat(outcome.unavailableDimensions()).isEmpty();
        assertThat(outcome.trace())
                .isEqualTo(new EvaluationService.EvaluationTrace(
                        EvaluationRubric.SCHEMA_VERSION, EvaluationPromptTemplate.VERSION, "fake"));
    }
}
