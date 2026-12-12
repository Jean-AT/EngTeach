package com.apps.englishteach.evaluation.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.practice.domain.PracticeSessionId;
import com.apps.englishteach.question.domain.QuestionId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluationTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void completingEvaluationProducesResultAndScore() {
        Evaluation evaluation = Evaluation.pending(
                EvaluationId.newId(), PracticeSessionId.newId(), LearnerId.newId(), T0);

        Evaluation completed = evaluation.complete(List.of(
                new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.CORRECT),
                new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.CORRECT),
                new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.PARTIALLY_CORRECT),
                new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.INCORRECT)), T0.plusSeconds(1));

        assertTrue(completed.isCompleted());
        assertEquals(63, completed.result().orElseThrow().score());
    }

    @Test
    void pendingEvaluationCanFail() {
        Evaluation failed = Evaluation.pending(
                EvaluationId.newId(), PracticeSessionId.newId(), LearnerId.newId(), T0)
                .fail(T0.plusSeconds(1));

        assertEquals(EvaluationStatus.FAILED, failed.status());
        assertTrue(failed.result().isEmpty());
    }

    @Test
    void completedEvaluationCannotBeCompletedAgain() {
        Evaluation completed = Evaluation.pending(
                EvaluationId.newId(), PracticeSessionId.newId(), LearnerId.newId(), T0)
                .complete(List.of(new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.CORRECT)),
                        T0.plusSeconds(1));

        assertThrows(IllegalStateException.class, () -> completed.complete(
                List.of(new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.CORRECT)),
                T0.plusSeconds(2)));
    }
}
