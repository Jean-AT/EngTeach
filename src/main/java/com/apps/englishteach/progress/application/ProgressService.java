package com.apps.englishteach.progress.application;

import com.apps.englishteach.evaluation.domain.Evaluation;
import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.progress.domain.LearnerProgress;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class ProgressService {

    private final LearnerProgressRepository repository;
    private final Clock clock;

    public ProgressService(LearnerProgressRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public LearnerProgress recordCompletedEvaluation(Evaluation evaluation) {
        Objects.requireNonNull(evaluation, "evaluation must not be null");
        evaluation.result()
                .orElseThrow(() -> new IllegalArgumentException("Only completed evaluations update progress"));
        Instant now = clock.instant();
        LearnerProgress progress = repository.findByLearnerId(evaluation.learnerId())
                .orElseGet(() -> LearnerProgress.notStarted(evaluation.learnerId(), now));
        return repository.save(
                progress.recordCompletedEvaluation(evaluation.id(), evaluation.learnerId(), now));
    }

    public LearnerProgress find(LearnerId learnerId) {
        Objects.requireNonNull(learnerId, "learnerId must not be null");
        return repository.findByLearnerId(learnerId)
                .orElseThrow(() -> new IllegalArgumentException("Progress not found for learner: " + learnerId.value()));
    }
}
