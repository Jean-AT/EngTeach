package com.apps.englishteach.progress.domain;

import com.apps.englishteach.evaluation.domain.EvaluationId;
import com.apps.englishteach.learner.domain.LearnerId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LearnerProgressTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void firstEvaluationMovesProgressInProgress() {
        LearnerId learnerId = LearnerId.newId();
        EvaluationId evaluationId = EvaluationId.newId();

        LearnerProgress progress = LearnerProgress.notStarted(learnerId, T0)
                .recordCompletedEvaluation(evaluationId, learnerId, T0.plusSeconds(1));

        assertEquals(ProgressStatus.IN_PROGRESS, progress.status());
        assertEquals(1, progress.completedEvaluations());
        assertEquals(Set.of(evaluationId), progress.evaluationIds());
        assertEquals(T0.plusSeconds(1), progress.updatedAt());
    }

    @Test
    void identicalEvaluationIsNotCountedTwice() {
        LearnerId learnerId = LearnerId.newId();
        EvaluationId evaluationId = EvaluationId.newId();
        LearnerProgress progress = LearnerProgress.notStarted(learnerId, T0)
                .recordCompletedEvaluation(evaluationId, learnerId, T0.plusSeconds(1));

        LearnerProgress updated = progress.recordCompletedEvaluation(
                evaluationId, learnerId, T0.plusSeconds(2));

        assertSame(progress, updated);
        assertEquals(1, updated.completedEvaluations());
        assertEquals(T0.plusSeconds(1), updated.updatedAt());
    }

    @Test
    void evaluationsFromAnotherLearnerAreRejected() {
        LearnerId learnerId = LearnerId.newId();

        assertThrows(IllegalArgumentException.class, () -> LearnerProgress.notStarted(learnerId, T0)
                .recordCompletedEvaluation(EvaluationId.newId(), LearnerId.newId(), T0.plusSeconds(1)));
    }

    @Test
    void progressOnlyCountsActivityWithoutMastery() {
        LearnerId learnerId = LearnerId.newId();
        LearnerProgress progress = LearnerProgress.notStarted(learnerId, T0);

        for (int index = 0; index < 20; index++) {
            progress = progress.recordCompletedEvaluation(
                    EvaluationId.newId(), learnerId, T0.plusSeconds(index + 1));
        }

        assertEquals(ProgressStatus.IN_PROGRESS, progress.status());
        assertEquals(20, progress.completedEvaluations());
    }

    @Test
    void notStartedProgressCannotContainActivity() {
        assertThrows(IllegalArgumentException.class, () -> new LearnerProgress(
                LearnerId.newId(),
                ProgressStatus.NOT_STARTED,
                1,
                Set.of(EvaluationId.newId()),
                T0));
    }

    @Test
    void completedEvaluationCountMustMatchRecordedIds() {
        assertThrows(IllegalArgumentException.class, () -> new LearnerProgress(
                LearnerId.newId(),
                ProgressStatus.IN_PROGRESS,
                2,
                Set.of(EvaluationId.newId()),
                T0));
    }
}
