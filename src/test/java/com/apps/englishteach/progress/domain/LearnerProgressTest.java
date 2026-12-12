package com.apps.englishteach.progress.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LearnerProgressTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void firstEvaluationMovesProgressInProgress() {
        LearnerProgress progress = LearnerProgress.notStarted(LearnerId.newId(), T0)
                .recordCompletedEvaluation(3, 5, T0.plusSeconds(1));

        assertEquals(ProgressStatus.IN_PROGRESS, progress.status());
        assertEquals(1, progress.completedEvaluations());
        assertEquals(5, progress.totalAnswers());
    }

    @Test
    void enoughAccurateAnswersMasterTheLearner() {
        LearnerProgress progress = LearnerProgress.notStarted(LearnerId.newId(), T0)
                .recordCompletedEvaluation(5, 5, T0.plusSeconds(1))
                .recordCompletedEvaluation(5, 5, T0.plusSeconds(2));

        assertEquals(ProgressStatus.MASTERED, progress.status());
        assertEquals(10, progress.totalAnswers());
    }

    @Test
    void masteredProgressDoesNotRegressAfterWeakAnswers() {
        LearnerProgress mastered = LearnerProgress.notStarted(LearnerId.newId(), T0)
                .recordCompletedEvaluation(5, 5, T0.plusSeconds(1))
                .recordCompletedEvaluation(5, 5, T0.plusSeconds(2));

        LearnerProgress updated = mastered.recordCompletedEvaluation(0, 5, T0.plusSeconds(3));

        assertEquals(ProgressStatus.MASTERED, updated.status());
        assertEquals(15, updated.totalAnswers());
    }

    @Test
    void notStartedProgressCannotContainActivity() {
        assertThrows(IllegalArgumentException.class, () -> new LearnerProgress(
                LearnerId.newId(), ProgressStatus.NOT_STARTED, 1, 1, 1, T0));
    }

    @Test
    void invalidAnswerCountsAreRejected() {
        LearnerProgress progress = LearnerProgress.notStarted(LearnerId.newId(), T0);

        assertThrows(IllegalArgumentException.class,
                () -> progress.recordCompletedEvaluation(3, 2, T0.plusSeconds(1)));
    }
}
