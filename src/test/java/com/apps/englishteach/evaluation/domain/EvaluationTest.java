package com.apps.englishteach.evaluation.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.practice.domain.PracticeSessionId;
import com.apps.englishteach.question.domain.QuestionId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluationTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void completingEvaluationProducesDimensionalFeedbackWithoutOverallScore() {
        PracticeAttempt attempt = typedAttempt();
        Evaluation evaluation = Evaluation.pending(
                EvaluationId.newId(), attempt, LearnerId.newId(), T0);

        Evaluation completed = evaluation.complete(List.of(
                feedback(EvaluationDimension.GRAMMAR, 80),
                feedback(EvaluationDimension.CLARITY, 70),
                feedback(EvaluationDimension.RELEVANCE, 90),
                feedback(EvaluationDimension.TECHNICAL_COMMUNICATION, 60)), T0.plusSeconds(1));

        EvaluationResult result = completed.result().orElseThrow();

        assertTrue(completed.isCompleted());
        assertEquals(attempt, completed.attempt());
        assertEquals(4, result.dimensions().size());
        assertEquals(T0.plusSeconds(1), result.evaluatedAt());
        assertEquals(completed.updatedAt(), result.evaluatedAt());
    }

    @Test
    void typedAttemptsCannotHavePronunciationScores() {
        Evaluation evaluation = Evaluation.pending(
                EvaluationId.newId(), typedAttempt(), LearnerId.newId(), T0);

        assertThrows(IllegalArgumentException.class, () -> evaluation.complete(
                List.of(feedback(EvaluationDimension.PRONUNCIATION, 75)), T0.plusSeconds(1)));
    }

    @Test
    void unmeasuredDimensionsHaveNoScore() {
        Evaluation completed = Evaluation.pending(
                        EvaluationId.newId(), typedAttempt(), LearnerId.newId(), T0)
                .complete(List.of(feedback(EvaluationDimension.PRONUNCIATION, null)), T0.plusSeconds(1));

        assertFalse(completed.result().orElseThrow().dimensions().getFirst().score().isPresent());
    }

    @Test
    void spokenAttemptsCanHavePronunciationScores() {
        PracticeAttempt attempt = new PracticeAttempt(
                PracticeAttemptId.newId(),
                PracticeSessionId.newId(),
                QuestionId.newId(),
                InputMode.SPOKEN,
                "I led the migration",
                T0);

        Evaluation completed = Evaluation.pending(
                        EvaluationId.newId(), attempt, LearnerId.newId(), T0)
                .complete(List.of(feedback(EvaluationDimension.PRONUNCIATION, 75)), T0.plusSeconds(1));

        assertEquals(Optional.of(75),
                completed.result().orElseThrow().dimensions().getFirst().score());
    }

    @Test
    void pendingEvaluationCanFail() {
        Evaluation failed = Evaluation.pending(
                        EvaluationId.newId(), typedAttempt(), LearnerId.newId(), T0)
                .fail(T0.plusSeconds(1));

        assertEquals(EvaluationStatus.FAILED, failed.status());
        assertTrue(failed.result().isEmpty());
    }

    @Test
    void completedEvaluationCannotBeCompletedAgain() {
        Evaluation completed = Evaluation.pending(
                        EvaluationId.newId(), typedAttempt(), LearnerId.newId(), T0)
                .complete(List.of(feedback(EvaluationDimension.GRAMMAR, 80)), T0.plusSeconds(1));

        assertThrows(IllegalStateException.class, () -> completed.complete(
                List.of(feedback(EvaluationDimension.GRAMMAR, 80)), T0.plusSeconds(2)));
    }

    @Test
    void resultTimeMustStayWithinCreationAndUpdateTimes() {
        PracticeAttempt attempt = typedAttempt();
        EvaluationResult beforeCreation = new EvaluationResult(
                List.of(feedback(EvaluationDimension.GRAMMAR, 80)), T0.minusSeconds(1));
        EvaluationResult afterUpdate = new EvaluationResult(
                List.of(feedback(EvaluationDimension.GRAMMAR, 80)), T0.plusSeconds(2));

        assertThrows(IllegalArgumentException.class, () -> new Evaluation(
                EvaluationId.newId(),
                attempt,
                LearnerId.newId(),
                EvaluationStatus.COMPLETED,
                Optional.of(beforeCreation),
                T0,
                T0.plusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> new Evaluation(
                EvaluationId.newId(),
                attempt,
                LearnerId.newId(),
                EvaluationStatus.COMPLETED,
                Optional.of(afterUpdate),
                T0,
                T0.plusSeconds(1)));
    }

    @Test
    void completedEvaluationNeedsAResult() {
        assertThrows(IllegalArgumentException.class, () -> new Evaluation(
                EvaluationId.newId(),
                typedAttempt(),
                LearnerId.newId(),
                EvaluationStatus.COMPLETED,
                Optional.empty(),
                T0,
                T0.plusSeconds(1)));
    }

    @Test
    void evaluationCannotBeCreatedBeforeAttemptSubmission() {
        assertThrows(IllegalArgumentException.class, () -> new Evaluation(
                EvaluationId.newId(),
                typedAttempt(),
                LearnerId.newId(),
                EvaluationStatus.PENDING,
                Optional.empty(),
                T0.minusSeconds(1),
                T0));
    }

    @Test
    void scoreOutsideBoundsIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> feedback(EvaluationDimension.GRAMMAR, -1));
        assertThrows(IllegalArgumentException.class,
                () -> feedback(EvaluationDimension.GRAMMAR, 101));
    }

    @Test
    void duplicateDimensionsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluationResult(
                List.of(
                        feedback(EvaluationDimension.GRAMMAR, 80),
                        feedback(EvaluationDimension.GRAMMAR, 90)),
                T0));
    }

    @Test
    void blankAttemptAnswerIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PracticeAttempt(
                PracticeAttemptId.newId(),
                PracticeSessionId.newId(),
                QuestionId.newId(),
                InputMode.TYPED,
                "   ",
                T0));
    }

    @Test
    void feedbackCollectionsAreImmutable() {
        List<String> strengths = new ArrayList<>(List.of("Clear structure"));
        List<String> improvements = new ArrayList<>(List.of("Add an example"));
        DimensionFeedback feedback = new DimensionFeedback(
                EvaluationDimension.GRAMMAR,
                Optional.of(80),
                "Good grammar",
                strengths,
                improvements,
                "A stronger answer",
                "rubric-1");
        List<DimensionFeedback> dimensions = new ArrayList<>(List.of(feedback));

        strengths.add("Extra strength");
        improvements.add("Extra improvement");
        EvaluationResult result = new EvaluationResult(dimensions, T0);
        dimensions.add(feedback(EvaluationDimension.CLARITY, 70));

        assertEquals(List.of("Clear structure"), feedback.strengths());
        assertEquals(List.of("Add an example"), feedback.improvements());
        assertEquals(List.of(feedback), result.dimensions());
    }

    private static PracticeAttempt typedAttempt() {
        return new PracticeAttempt(
                PracticeAttemptId.newId(),
                PracticeSessionId.newId(),
                QuestionId.newId(),
                InputMode.TYPED,
                "The service uses constructor injection",
                T0);
    }

    private static DimensionFeedback feedback(EvaluationDimension dimension, Integer score) {
        return new DimensionFeedback(
                dimension,
                Optional.ofNullable(score),
                "Feedback for " + dimension,
                List.of("Clear structure"),
                List.of("Add an example"),
                "A stronger answer",
                "rubric-1");
    }
}
