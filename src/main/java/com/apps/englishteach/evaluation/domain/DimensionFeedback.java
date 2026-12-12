package com.apps.englishteach.evaluation.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record DimensionFeedback(
        EvaluationDimension dimension,
        Optional<Integer> score,
        String feedback,
        List<String> strengths,
        List<String> improvements,
        String suggestedAnswer,
        String rubricVersion) {

    public DimensionFeedback {
        Objects.requireNonNull(dimension, "dimension must not be null");
        score = score == null ? Optional.empty() : score;
        score.ifPresent(value -> {
            if (value < 0 || value > 100) {
                throw new IllegalArgumentException("score must be between 0 and 100");
            }
        });
        feedback = requireText(feedback, "feedback");
        strengths = strengths == null ? List.of() : List.copyOf(strengths);
        improvements = improvements == null ? List.of() : List.copyOf(improvements);
        suggestedAnswer = suggestedAnswer == null ? "" : suggestedAnswer.strip();
        rubricVersion = requireText(rubricVersion, "rubricVersion");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.strip();
    }
}
