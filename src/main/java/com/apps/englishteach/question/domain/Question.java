package com.apps.englishteach.question.domain;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record Question(
        QuestionId id,
        String prompt,
        QuestionType type,
        QuestionDifficulty difficulty,
        List<AnswerOption> options,
        QuestionStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public Question {
        Objects.requireNonNull(id, "id must not be null");
        prompt = requirePrompt(prompt);
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(difficulty, "difficulty must not be null");
        options = options == null ? List.of() : List.copyOf(options);
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("updatedAt must not be before createdAt");
        }
        validateOptions(type, options);
    }

    public static Question draft(
            QuestionId id,
            String prompt,
            QuestionType type,
            QuestionDifficulty difficulty,
            List<AnswerOption> options,
            Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Question(id, prompt, type, difficulty, options, QuestionStatus.DRAFT, now, now);
    }

    public Question publish(Instant now) {
        if (status != QuestionStatus.DRAFT) {
            throw new IllegalStateException("Only draft questions can be published");
        }
        return new Question(id, prompt, type, difficulty, options, QuestionStatus.PUBLISHED, createdAt, requireLater(now));
    }

    public Question archive(Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Question is already archived");
        }
        return new Question(id, prompt, type, difficulty, options, QuestionStatus.ARCHIVED, createdAt, requireLater(now));
    }

    public boolean isPublished() {
        return status == QuestionStatus.PUBLISHED;
    }

    private Instant requireLater(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (now.isBefore(updatedAt)) {
            throw new IllegalArgumentException("now must not be before the last update");
        }
        return now;
    }

    private static String requirePrompt(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("prompt must not be blank");
        }
        String normalized = value.strip();
        if (normalized.length() > 1000) {
            throw new IllegalArgumentException("prompt must be at most 1000 characters");
        }
        return normalized;
    }

    private static void validateOptions(QuestionType type, List<AnswerOption> options) {
        switch (type) {
            case SHORT_TEXT -> {
                if (!options.isEmpty()) {
                    throw new IllegalArgumentException("short-text questions cannot define options");
                }
            }
            case TRUE_FALSE -> validateChoiceOptions(options, 2, 2, 1);
            case SINGLE_CHOICE -> validateChoiceOptions(options, 2, Integer.MAX_VALUE, 1);
            case MULTIPLE_CHOICE -> {
                validateChoiceOptions(options, 2, Integer.MAX_VALUE, 1);
                if (options.stream().noneMatch(AnswerOption::correct)) {
                    throw new IllegalArgumentException("multiple-choice questions need at least one correct option");
                }
            }
        }
        long distinctTexts = options.stream()
                .map(option -> option.text().toLowerCase(Locale.ROOT))
                .distinct()
                .count();
        if (distinctTexts != options.size()) {
            throw new IllegalArgumentException("option texts must be unique");
        }
    }

    private static void validateChoiceOptions(
            List<AnswerOption> options, int minimumSize, int maximumSize, int correctCount) {
        if (options.size() < minimumSize || options.size() > maximumSize) {
            throw new IllegalArgumentException(
                    "question requires between " + minimumSize + " and " + maximumSize + " options");
        }
        long correctOptions = options.stream().filter(AnswerOption::correct).count();
        if (correctOptions != correctCount) {
            throw new IllegalArgumentException("question requires exactly " + correctCount + " correct option(s)");
        }
    }
}
