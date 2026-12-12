package com.apps.englishteach.progress.application;

import com.apps.englishteach.evaluation.domain.DimensionFeedback;
import com.apps.englishteach.evaluation.domain.Evaluation;
import com.apps.englishteach.evaluation.domain.EvaluationDimension;
import com.apps.englishteach.evaluation.domain.EvaluationId;
import com.apps.englishteach.evaluation.domain.InputMode;
import com.apps.englishteach.evaluation.domain.PracticeAttempt;
import com.apps.englishteach.evaluation.domain.PracticeAttemptId;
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
        Evaluation evaluation = completedEvaluation(learnerId, T0);

        LearnerProgress progress = service.recordCompletedEvaluation(evaluation);

        assertEquals(ProgressStatus.IN_PROGRESS, progress.status());
        assertEquals(1, progress.completedEvaluations());
        assertEquals(progress, repository.findByLearnerId(learnerId).orElseThrow());
    }

    @Test
    void sameEvaluationIsCountedOnlyOnce() {
        InMemoryProgressRepository repository = new InMemoryProgressRepository();
        ProgressService service = new ProgressService(repository, Clock.fixed(T0, ZoneOffset.UTC));
        LearnerId learnerId = LearnerId.newId();
        Evaluation evaluation = completedEvaluation(learnerId, T0);

        service.recordCompletedEvaluation(evaluation);
        LearnerProgress progress = service.recordCompletedEvaluation(evaluation);

        assertEquals(1, progress.completedEvaluations());
    }

    @Test
    void pendingEvaluationCannotUpdateProgress() {
        ProgressService service = new ProgressService(
                new InMemoryProgressRepository(), Clock.fixed(T0, ZoneOffset.UTC));
        Evaluation pending = Evaluation.pending(
                EvaluationId.newId(), typedAttempt(), LearnerId.newId(), T0);

        assertThrows(IllegalArgumentException.class, () -> service.recordCompletedEvaluation(pending));
    }

    @Test
    void evaluationDoesNotContaminateAnotherLearnersProgress() {
        InMemoryProgressRepository repository = new InMemoryProgressRepository();
        ProgressService service = new ProgressService(repository, Clock.fixed(T0, ZoneOffset.UTC));
        LearnerId evaluatedLearner = LearnerId.newId();
        LearnerId otherLearner = LearnerId.newId();
        LearnerProgress otherProgress = LearnerProgress.notStarted(otherLearner, T0);
        repository.save(otherProgress);

        service.recordCompletedEvaluation(completedEvaluation(evaluatedLearner, T0));

        assertEquals(LearnerProgress.notStarted(otherLearner, T0),
                repository.findByLearnerId(otherLearner).orElseThrow());
        assertEquals(1, repository.findByLearnerId(evaluatedLearner).orElseThrow().completedEvaluations());
    }

    private static Evaluation completedEvaluation(LearnerId learnerId, Instant now) {
        return Evaluation.pending(
                        EvaluationId.newId(), typedAttempt(), learnerId, now)
                .complete(List.of(new DimensionFeedback(
                        EvaluationDimension.GRAMMAR,
                        Optional.of(80),
                        "Good grammar",
                        List.of("Clear"),
                        List.of("Add detail"),
                        "A stronger answer",
                        "rubric-1")), now);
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
