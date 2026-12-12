package com.apps.englishteach.progress.domain;

import com.apps.englishteach.evaluation.domain.EvaluationId;
import com.apps.englishteach.learner.domain.LearnerId;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public record LearnerProgress(
        LearnerId learnerId,
        ProgressStatus status,
        int completedEvaluations,
        Set<EvaluationId> evaluationIds,
        Instant updatedAt) {

    public LearnerProgress {
        Objects.requireNonNull(learnerId, "learnerId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        evaluationIds = evaluationIds == null ? Set.of() : Set.copyOf(evaluationIds);
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (completedEvaluations < 0) {
            throw new IllegalArgumentException("completedEvaluations must not be negative");
        }
        if (completedEvaluations != evaluationIds.size()) {
            throw new IllegalArgumentException("completedEvaluations must match the recorded evaluation ids");
        }
        validateStatus(status, completedEvaluations);
    }

    public static LearnerProgress notStarted(LearnerId learnerId, Instant now) {
        return new LearnerProgress(learnerId, ProgressStatus.NOT_STARTED, 0, Set.of(), now);
    }

    public LearnerProgress recordCompletedEvaluation(
            EvaluationId evaluationId, LearnerId evaluationLearnerId, Instant now) {
        Objects.requireNonNull(evaluationId, "evaluationId must not be null");
        Objects.requireNonNull(evaluationLearnerId, "evaluationLearnerId must not be null");
        Objects.requireNonNull(now, "now must not be null");
        if (!learnerId.equals(evaluationLearnerId)) {
            throw new IllegalArgumentException("Evaluation belongs to a different learner");
        }
        if (evaluationIds.contains(evaluationId)) {
            return this;
        }
        if (now.isBefore(updatedAt)) {
            throw new IllegalArgumentException("now must not be before the last update");
        }
        Set<EvaluationId> updatedEvaluationIds = new HashSet<>(evaluationIds);
        updatedEvaluationIds.add(evaluationId);
        return new LearnerProgress(
                learnerId,
                ProgressStatus.IN_PROGRESS,
                completedEvaluations + 1,
                updatedEvaluationIds,
                now);
    }

    private static void validateStatus(ProgressStatus status, int completedEvaluations) {
        switch (status) {
            case NOT_STARTED -> {
                if (completedEvaluations != 0) {
                    throw new IllegalArgumentException("not-started progress cannot contain activity");
                }
            }
            case IN_PROGRESS -> {
                if (completedEvaluations == 0) {
                    throw new IllegalArgumentException("in-progress progress needs a completed evaluation");
                }
            }
        }
    }
}
