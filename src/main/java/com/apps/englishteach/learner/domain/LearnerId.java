package com.apps.englishteach.learner.domain;

import java.util.Objects;
import java.util.UUID;

public record LearnerId(UUID value) {

    public LearnerId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static LearnerId newId() {
        return new LearnerId(UUID.randomUUID());
    }

    public static LearnerId from(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return new LearnerId(UUID.fromString(value));
    }
}
