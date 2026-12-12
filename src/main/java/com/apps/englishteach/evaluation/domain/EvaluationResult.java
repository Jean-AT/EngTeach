package com.apps.englishteach.evaluation.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record EvaluationResult(List<EvaluatedAnswer> answers, int score, Instant evaluatedAt) {

    public EvaluationResult {
        answers = answers == null ? List.of() : List.copyOf(answers);
        if (answers.isEmpty()) {
            throw new IllegalArgumentException("An evaluation result needs at least one answer");
        }
        if (new HashSet<>(answers.stream().map(EvaluatedAnswer::questionId).toList()).size() != answers.size()) {
            throw new IllegalArgumentException("Answer question ids must be unique");
        }
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("score must be between 0 and 100");
        }
        Objects.requireNonNull(evaluatedAt, "evaluatedAt must not be null");
    }

    public static EvaluationResult from(List<EvaluatedAnswer> answers, Instant evaluatedAt) {
        Objects.requireNonNull(answers, "answers must not be null");
        if (answers.isEmpty()) {
            throw new IllegalArgumentException("An evaluation result needs at least one answer");
        }
        int points = answers.stream().mapToInt(answer -> answer.outcome().points()).sum();
        int score = Math.round(points * 100f / (2f * answers.size()));
        return new EvaluationResult(answers, score, evaluatedAt);
    }
}
