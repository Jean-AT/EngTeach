package com.apps.englishteach.evaluation.domain;

import com.apps.englishteach.learner.domain.LearnerId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Evaluation(
        EvaluationId id,
        PracticeAttempt attempt,
        LearnerId learnerId,
        EvaluationStatus status,
        Optional<EvaluationResult> result,
        Instant createdAt,
        Instant updatedAt) {

    public Evaluation {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(attempt, "attempt must not be null");
        Objects.requireNonNull(learnerId, "learnerId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        result = result == null ? Optional.empty() : result;
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        if (createdAt.isBefore(attempt.submittedAt())) {
            throw new IllegalArgumentException("createdAt must not be before attempt submission");
        }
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
            if (value.evaluatedAt().isAfter(updatedAt)) {
                throw new IllegalArgumentException("Result must not be evaluated after the last update");
            }
            rejectPronunciationScoresForTypedAttempt(attempt, value);
        });
    }

    public static Evaluation pending(
            EvaluationId id, PracticeAttempt attempt, LearnerId learnerId, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Evaluation(
                id, attempt, learnerId, EvaluationStatus.PENDING, Optional.empty(), now, now);
    }

    public Evaluation start(Instant now) {
        if (status != EvaluationStatus.PENDING) {
            throw new IllegalStateException("Only pending evaluations can be started");
        }
        return new Evaluation(
                id,
                attempt,
                learnerId,
                EvaluationStatus.IN_PROGRESS,
                Optional.empty(),
                createdAt,
                requireLater(now));
    }

    public Evaluation complete(List<DimensionFeedback> dimensions, Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Evaluation is already finished");
        }
        Objects.requireNonNull(now, "now must not be null");
        requireLater(now);
        EvaluationResult evaluationResult = new EvaluationResult(dimensions, now);
        return new Evaluation(
                id,
                attempt,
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
                id,
                attempt,
                learnerId,
                EvaluationStatus.FAILED,
                Optional.empty(),
                createdAt,
                requireLater(now));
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

    private static void rejectPronunciationScoresForTypedAttempt(
            PracticeAttempt attempt, EvaluationResult result) {
        if (attempt.inputMode() != InputMode.TYPED) {
            return;
        }
        boolean scoredPronunciation = result.dimensions().stream()
                .anyMatch(feedback -> feedback.dimension() == EvaluationDimension.PRONUNCIATION
                        && feedback.score().isPresent());
        if (scoredPronunciation) {
            throw new IllegalArgumentException("Typed attempts must not have pronunciation scores");
        }
    }
}
