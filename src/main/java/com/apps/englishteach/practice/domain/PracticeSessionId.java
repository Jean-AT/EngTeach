package com.apps.englishteach.practice.domain;

import java.util.Objects;
import java.util.UUID;

public record PracticeSessionId(UUID value) {

    public PracticeSessionId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PracticeSessionId newId() {
        return new PracticeSessionId(UUID.randomUUID());
    }

    public static PracticeSessionId from(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return new PracticeSessionId(UUID.fromString(value));
    }
}
