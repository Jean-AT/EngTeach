package com.apps.englishteach.question.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record Question(
        QuestionId id,
        String prompt,
        InterviewCategory category,
        QuestionDifficulty difficulty,
        List<String> expectedCompetencies,
        QuestionStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static final int MAX_PROMPT_LENGTH = 1000;
    public static final int MAX_COMPETENCY_LENGTH = 200;

    public Question {
        Objects.requireNonNull(id, "id must not be null");
        prompt = requirePrompt(prompt);
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(difficulty, "difficulty must not be null");
        expectedCompetencies = requireCompetencies(expectedCompetencies);
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("updatedAt must not be before createdAt");
        }
    }

    public static Question draft(
            QuestionId id,
            String prompt,
            InterviewCategory category,
            QuestionDifficulty difficulty,
            List<String> expectedCompetencies,
            Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Question(
                id, prompt, category, difficulty, expectedCompetencies, QuestionStatus.DRAFT, now, now);
    }

    public Question publish(Instant now) {
        if (status != QuestionStatus.DRAFT) {
            throw new IllegalStateException("Only draft questions can be published");
        }
        return new Question(
                id,
                prompt,
                category,
                difficulty,
                expectedCompetencies,
                QuestionStatus.PUBLISHED,
                createdAt,
                requireLater(now));
    }

    public Question archive(Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Question is already archived");
        }
        return new Question(
                id,
                prompt,
                category,
                difficulty,
                expectedCompetencies,
                QuestionStatus.ARCHIVED,
                createdAt,
                requireLater(now));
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
        if (normalized.length() > MAX_PROMPT_LENGTH) {
            throw new IllegalArgumentException(
                    "prompt must be at most " + MAX_PROMPT_LENGTH + " characters");
        }
        return normalized;
    }

    private static List<String> requireCompetencies(List<String> competencies) {
        if (competencies == null || competencies.isEmpty()) {
            throw new IllegalArgumentException("expectedCompetencies must not be empty");
        }
        List<String> normalized = competencies.stream()
                .map(Question::requireCompetency)
                .toList();
        if (new HashSet<>(normalized.stream().map(value -> value.toLowerCase(Locale.ROOT)).toList())
                .size() != normalized.size()) {
            throw new IllegalArgumentException("expected competencies must be unique");
        }
        return List.copyOf(normalized);
    }

    private static String requireCompetency(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("expected competency must not be blank");
        }
        String normalized = value.strip();
        if (normalized.length() > MAX_COMPETENCY_LENGTH) {
            throw new IllegalArgumentException(
                    "expected competency must be at most " + MAX_COMPETENCY_LENGTH + " characters");
        }
        return normalized;
    }
}
