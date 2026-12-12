package com.apps.englishteach.evaluation.domain;

import java.util.Objects;
import java.util.UUID;

public record EvaluationId(UUID value) {

    public EvaluationId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static EvaluationId newId() {
        return new EvaluationId(UUID.randomUUID());
    }

    public static EvaluationId from(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return new EvaluationId(UUID.fromString(value));
    }
}
