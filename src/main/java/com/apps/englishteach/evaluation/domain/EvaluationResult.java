package com.apps.englishteach.evaluation.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record EvaluationResult(List<DimensionFeedback> dimensions, Instant evaluatedAt) {

    public EvaluationResult {
        dimensions = dimensions == null ? List.of() : List.copyOf(dimensions);
        if (dimensions.isEmpty()) {
            throw new IllegalArgumentException("An evaluation result needs at least one dimension");
        }
        if (new HashSet<>(dimensions.stream().map(DimensionFeedback::dimension).toList()).size()
                != dimensions.size()) {
            throw new IllegalArgumentException("Dimension feedback must be unique per dimension");
        }
        Objects.requireNonNull(evaluatedAt, "evaluatedAt must not be null");
    }
}
