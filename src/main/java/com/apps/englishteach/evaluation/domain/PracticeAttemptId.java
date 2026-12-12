package com.apps.englishteach.evaluation.domain;

import java.util.Objects;
import java.util.UUID;

public record PracticeAttemptId(UUID value) {

    public PracticeAttemptId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PracticeAttemptId newId() {
        return new PracticeAttemptId(UUID.randomUUID());
    }

    public static PracticeAttemptId from(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return new PracticeAttemptId(UUID.fromString(value));
    }
}
