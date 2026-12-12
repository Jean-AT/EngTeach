package com.apps.englishteach.practice.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.question.domain.QuestionId;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record PracticeSession(
        PracticeSessionId id,
        LearnerId learnerId,
        List<QuestionId> questionIds,
        PracticeStatus status,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt) {

    public PracticeSession {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(learnerId, "learnerId must not be null");
        questionIds = questionIds == null ? List.of() : List.copyOf(questionIds);
        if (questionIds.isEmpty()) {
            throw new IllegalArgumentException("A practice session needs at least one question");
        }
        if (new HashSet<>(questionIds).size() != questionIds.size()) {
            throw new IllegalArgumentException("Question ids must be unique");
        }
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        validateTimeline(status, createdAt, startedAt, finishedAt);
    }

    public static PracticeSession create(
            PracticeSessionId id, LearnerId learnerId, List<QuestionId> questionIds, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new PracticeSession(id, learnerId, questionIds, PracticeStatus.CREATED, now, null, null);
    }

    public PracticeSession start(Instant now) {
        requireStatus(PracticeStatus.CREATED, "Only created sessions can be started");
        Objects.requireNonNull(now, "now must not be null");
        requireNotBefore(now, createdAt);
        return new PracticeSession(id, learnerId, questionIds, PracticeStatus.IN_PROGRESS, createdAt, now, null);
    }

    public PracticeSession complete(Instant now) {
        requireStatus(PracticeStatus.IN_PROGRESS, "Only in-progress sessions can be completed");
        Objects.requireNonNull(now, "now must not be null");
        requireNotBefore(now, startedAt);
        return new PracticeSession(id, learnerId, questionIds, PracticeStatus.COMPLETED, createdAt, startedAt, now);
    }

    public PracticeSession abandon(Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Session is already finished");
        }
        Objects.requireNonNull(now, "now must not be null");
        requireNotBefore(now, createdAt);
        return new PracticeSession(id, learnerId, questionIds, PracticeStatus.ABANDONED, createdAt, startedAt, now);
    }

    public boolean isFinished() {
        return status.isTerminal();
    }

    private void requireStatus(PracticeStatus expected, String message) {
        if (status != expected) {
            throw new IllegalStateException(message);
        }
    }

    private static void validateTimeline(
            PracticeStatus status, Instant createdAt, Instant startedAt, Instant finishedAt) {
        switch (status) {
            case CREATED -> {
                requireEmpty(startedAt, "startedAt");
                requireEmpty(finishedAt, "finishedAt");
            }
            case IN_PROGRESS -> {
                requirePresent(startedAt, "startedAt");
                requireEmpty(finishedAt, "finishedAt");
                requireNotBefore(startedAt, createdAt);
            }
            case COMPLETED -> {
                requirePresent(startedAt, "startedAt");
                requirePresent(finishedAt, "finishedAt");
                requireNotBefore(startedAt, createdAt);
                requireNotBefore(finishedAt, startedAt);
            }
            case ABANDONED -> {
                requirePresent(finishedAt, "finishedAt");
                requireNotBefore(finishedAt, createdAt);
                if (startedAt != null) {
                    requireNotBefore(startedAt, createdAt);
                    requireNotBefore(finishedAt, startedAt);
                }
            }
        }
    }

    private static void requirePresent(Instant value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must be present");
        }
    }

    private static void requireEmpty(Instant value, String field) {
        if (value != null) {
            throw new IllegalArgumentException(field + " must be empty");
        }
    }

    private static void requireNotBefore(Instant value, Instant reference) {
        if (value.isBefore(reference)) {
            throw new IllegalArgumentException("Timestamp must not be before " + reference);
        }
    }
}
