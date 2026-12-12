package com.apps.englishteach.progress.domain;

import com.apps.englishteach.learner.domain.LearnerId;

import java.time.Instant;
import java.util.Objects;

public record LearnerProgress(
        LearnerId learnerId,
        ProgressStatus status,
        int completedEvaluations,
        int correctAnswers,
        int totalAnswers,
        Instant updatedAt) {

    public static final int MASTERY_MIN_ANSWERS = 10;
    public static final double MASTERY_ACCURACY = 0.8;

    public LearnerProgress {
        Objects.requireNonNull(learnerId, "learnerId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (completedEvaluations < 0) {
            throw new IllegalArgumentException("completedEvaluations must not be negative");
        }
        if (correctAnswers < 0 || totalAnswers < 0) {
            throw new IllegalArgumentException("Answer counters must not be negative");
        }
        if (correctAnswers > totalAnswers) {
            throw new IllegalArgumentException("correctAnswers must not exceed totalAnswers");
        }
        validateStatus(status, completedEvaluations, correctAnswers, totalAnswers);
    }

    public static LearnerProgress notStarted(LearnerId learnerId, Instant now) {
        return new LearnerProgress(learnerId, ProgressStatus.NOT_STARTED, 0, 0, 0, now);
    }

    public LearnerProgress recordCompletedEvaluation(int correct, int total, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (total <= 0) {
            throw new IllegalArgumentException("A completed evaluation must contain at least one answer");
        }
        if (correct < 0 || correct > total) {
            throw new IllegalArgumentException("correct must be between 0 and total");
        }
        if (now.isBefore(updatedAt)) {
            throw new IllegalArgumentException("now must not be before the last update");
        }
        int newCorrect = correctAnswers + correct;
        int newTotal = totalAnswers + total;
        int newCompleted = completedEvaluations + 1;
        ProgressStatus newStatus = status == ProgressStatus.MASTERED
                ? ProgressStatus.MASTERED
                : nextStatus(newCorrect, newTotal);
        return new LearnerProgress(
                learnerId, newStatus, newCompleted, newCorrect, newTotal, now);
    }

    public double accuracy() {
        return totalAnswers == 0 ? 0.0 : (double) correctAnswers / totalAnswers;
    }

    private static ProgressStatus nextStatus(int correctAnswers, int totalAnswers) {
        boolean mastered = totalAnswers >= MASTERY_MIN_ANSWERS
                && (double) correctAnswers / totalAnswers >= MASTERY_ACCURACY;
        return mastered ? ProgressStatus.MASTERED : ProgressStatus.IN_PROGRESS;
    }

    private static void validateStatus(
            ProgressStatus status, int completedEvaluations, int correctAnswers, int totalAnswers) {
        switch (status) {
            case NOT_STARTED -> {
                if (completedEvaluations != 0 || correctAnswers != 0 || totalAnswers != 0) {
                    throw new IllegalArgumentException("not-started progress cannot contain activity");
                }
            }
            case IN_PROGRESS -> {
                if (completedEvaluations == 0 || totalAnswers == 0) {
                    throw new IllegalArgumentException("in-progress progress needs a completed evaluation with answers");
                }
                if (totalAnswers >= MASTERY_MIN_ANSWERS
                        && (double) correctAnswers / totalAnswers >= MASTERY_ACCURACY) {
                    throw new IllegalArgumentException("mastered progress cannot be marked in progress");
                }
            }
            case MASTERED -> {
                if (completedEvaluations == 0 || totalAnswers < MASTERY_MIN_ANSWERS) {
                    throw new IllegalArgumentException("mastered progress needs enough answered questions");
                }
            }
        }
    }
}
