package com.apps.englishteach.evaluation.application;

import com.apps.englishteach.evaluation.domain.EvaluatedAnswer;
import com.apps.englishteach.evaluation.domain.Evaluation;
import com.apps.englishteach.evaluation.domain.EvaluationId;
import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.practice.domain.PracticeSessionId;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class EvaluationService {

    private final EvaluationRepository repository;
    private final Clock clock;

    public EvaluationService(EvaluationRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Evaluation createPending(PracticeSessionId practiceSessionId, LearnerId learnerId) {
        Evaluation evaluation = Evaluation.pending(
                EvaluationId.newId(), practiceSessionId, learnerId, clock.instant());
        return repository.save(evaluation);
    }

    public Evaluation start(EvaluationId id) {
        return save(load(id).start(clock.instant()));
    }

    public Evaluation complete(EvaluationId id, List<EvaluatedAnswer> answers) {
        return save(load(id).complete(answers, clock.instant()));
    }

    public Evaluation fail(EvaluationId id) {
        return save(load(id).fail(clock.instant()));
    }

    public Evaluation find(EvaluationId id) {
        return load(id);
    }

    private Evaluation load(EvaluationId id) {
        Objects.requireNonNull(id, "id must not be null");
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Evaluation not found: " + id.value()));
    }

    private Evaluation save(Evaluation evaluation) {
        return repository.save(evaluation);
    }
}
