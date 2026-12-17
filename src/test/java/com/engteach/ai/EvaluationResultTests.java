package com.engteach.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class EvaluationResultTests {

    @Test
    void rubricDocumentsEverySupportedScore() {
        assertThat(EvaluationRubric.scoreMeaning(0)).isEqualTo("not demonstrated");
        assertThat(EvaluationRubric.scoreMeaning(3)).isEqualTo("competent");
        assertThat(EvaluationRubric.scoreMeaning(5)).isEqualTo("exceptional");
    }

    @Test
    void acceptsCompleteResultWithPronunciationNotEvaluated() {
        EvaluationResult result =
                completeResult(new EvaluationResult.Pronunciation(false, null, "Audio was not provided"));

        assertThat(result.schemaVersion()).isEqualTo(EvaluationRubric.SCHEMA_VERSION);
    }

    @Test
    void rejectsIncompleteAndContradictoryResults() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new EvaluationResult(
                        EvaluationRubric.SCHEMA_VERSION,
                        null,
                        score(),
                        score(),
                        score(),
                        List.of("strength"),
                        List.of("improvement"),
                        "improved answer",
                        new EvaluationResult.Pronunciation(false, null, "not evaluated")));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> completeResult(new EvaluationResult.Pronunciation(false, 3, "not evaluated")));
    }

    private static EvaluationResult completeResult(EvaluationResult.Pronunciation pronunciation) {
        return new EvaluationResult(
                EvaluationRubric.SCHEMA_VERSION,
                score(),
                score(),
                score(),
                score(),
                List.of("strength"),
                List.of("improvement"),
                "improved answer",
                pronunciation);
    }

    private static EvaluationResult.Score score() {
        return new EvaluationResult.Score(3, "clear evidence");
    }
}
