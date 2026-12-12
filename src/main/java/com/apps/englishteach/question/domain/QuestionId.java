package com.apps.englishteach.question.domain;

import java.util.Objects;
import java.util.UUID;

public record QuestionId(UUID value) {

    public QuestionId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static QuestionId newId() {
        return new QuestionId(UUID.randomUUID());
    }

    public static QuestionId from(String value) {
        Objects.requireNonNull(value, "value must not be null");
        return new QuestionId(UUID.fromString(value));
    }
}
