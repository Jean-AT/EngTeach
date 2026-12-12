package com.apps.englishteach.progress.application;

import com.apps.englishteach.evaluation.domain.AnswerOutcome;
import com.apps.englishteach.evaluation.domain.EvaluatedAnswer;
import com.apps.englishteach.evaluation.domain.Evaluation;
import com.apps.englishteach.evaluation.domain.EvaluationId;
import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.practice.domain.PracticeSessionId;
import com.apps.englishteach.progress.domain.LearnerProgress;
import com.apps.englishteach.progress.domain.ProgressStatus;
import com.apps.englishteach.question.domain.QuestionId;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProgressServiceTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void completedEvaluationUpdatesProgressThroughRepositoryPort() {
        InMemoryProgressRepository repository = new InMemoryProgressRepository();
        ProgressService service = new ProgressService(repository, Clock.fixed(T0, ZoneOffset.UTC));
        LearnerId learnerId = LearnerId.newId();
        Evaluation evaluation = Evaluation.pending(
                        EvaluationId.newId(), PracticeSessionId.newId(), learnerId, T0)
                .complete(List.of(
                        new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.CORRECT),
                        new EvaluatedAnswer(QuestionId.newId(), AnswerOutcome.INCORRECT)), T0);

        LearnerProgress progress = service.recordCompletedEvaluation(evaluation);

        assertEquals(ProgressStatus.IN_PROGRESS, progress.status());
        assertEquals(1, progress.completedEvaluations());
        assertEquals(1, progress.correctAnswers());
        assertEquals(2, progress.totalAnswers());
        assertEquals(progress, repository.findByLearnerId(learnerId).orElseThrow());
    }

    @Test
    void pendingEvaluationCannotUpdateProgress() {
        ProgressService service = new ProgressService(
                new InMemoryProgressRepository(), Clock.fixed(T0, ZoneOffset.UTC));
        Evaluation pending = Evaluation.pending(
                EvaluationId.newId(), PracticeSessionId.newId(), LearnerId.newId(), T0);

        assertThrows(IllegalArgumentException.class, () -> service.recordCompletedEvaluation(pending));
    }

    private static final class InMemoryProgressRepository implements LearnerProgressRepository {

        private final Map<LearnerId, LearnerProgress> progressByLearner = new HashMap<>();

        @Override
        public Optional<LearnerProgress> findByLearnerId(LearnerId learnerId) {
            return Optional.ofNullable(progressByLearner.get(learnerId));
        }

        @Override
        public LearnerProgress save(LearnerProgress progress) {
            progressByLearner.put(progress.learnerId(), progress);
            return progress;
        }
    }
}
