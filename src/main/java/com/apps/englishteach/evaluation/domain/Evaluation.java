package com.apps.englishteach.evaluation.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.practice.domain.PracticeSessionId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Evaluation(
        EvaluationId id,
        PracticeSessionId practiceSessionId,
        LearnerId learnerId,
        EvaluationStatus status,
        Optional<EvaluationResult> result,
        Instant createdAt,
        Instant updatedAt) {

    public Evaluation {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(practiceSessionId, "practiceSessionId must not be null");
        Objects.requireNonNull(learnerId, "learnerId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        result = result == null ? Optional.empty() : result;
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("updatedAt must not be before createdAt");
        }
        if (status == EvaluationStatus.COMPLETED && result.isEmpty()) {
            throw new IllegalArgumentException("Completed evaluations need a result");
        }
        if (status != EvaluationStatus.COMPLETED && result.isPresent()) {
            throw new IllegalArgumentException("Only completed evaluations can expose a result");
        }
        result.ifPresent(value -> {
            if (value.evaluatedAt().isBefore(createdAt)) {
                throw new IllegalArgumentException("Result must not be evaluated before creation");
            }
        });
    }

    public static Evaluation pending(
            EvaluationId id, PracticeSessionId practiceSessionId, LearnerId learnerId, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Evaluation(
                id, practiceSessionId, learnerId, EvaluationStatus.PENDING, Optional.empty(), now, now);
    }

    public Evaluation start(Instant now) {
        if (status != EvaluationStatus.PENDING) {
            throw new IllegalStateException("Only pending evaluations can be started");
        }
        return new Evaluation(
                id, practiceSessionId, learnerId, EvaluationStatus.IN_PROGRESS, Optional.empty(), createdAt, requireLater(now));
    }

    public Evaluation complete(List<EvaluatedAnswer> answers, Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Evaluation is already finished");
        }
        Objects.requireNonNull(now, "now must not be null");
        requireLater(now);
        EvaluationResult evaluationResult = EvaluationResult.from(answers, now);
        return new Evaluation(
                id,
                practiceSessionId,
                learnerId,
                EvaluationStatus.COMPLETED,
                Optional.of(evaluationResult),
                createdAt,
                now);
    }

    public Evaluation fail(Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Evaluation is already finished");
        }
        return new Evaluation(
                id, practiceSessionId, learnerId, EvaluationStatus.FAILED, Optional.empty(), createdAt, requireLater(now));
    }

    public boolean isCompleted() {
        return status == EvaluationStatus.COMPLETED;
    }

    private Instant requireLater(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (now.isBefore(updatedAt)) {
            throw new IllegalArgumentException("now must not be before the last update");
        }
        return now;
    }
}
