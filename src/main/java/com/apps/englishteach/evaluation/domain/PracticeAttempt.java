package com.apps.englishteach.evaluation.domain;

import com.apps.englishteach.practice.domain.PracticeSessionId;
import com.apps.englishteach.question.domain.QuestionId;

import java.time.Instant;
import java.util.Objects;

public record PracticeAttempt(
        PracticeAttemptId id,
        PracticeSessionId practiceSessionId,
        QuestionId questionId,
        InputMode inputMode,
        String answer,
        Instant submittedAt) {

    public PracticeAttempt {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(practiceSessionId, "practiceSessionId must not be null");
        Objects.requireNonNull(questionId, "questionId must not be null");
        Objects.requireNonNull(inputMode, "inputMode must not be null");
        answer = requireAnswer(answer);
        Objects.requireNonNull(submittedAt, "submittedAt must not be null");
    }

    private static String requireAnswer(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("answer must not be blank");
        }
        return value.strip();
    }
}
