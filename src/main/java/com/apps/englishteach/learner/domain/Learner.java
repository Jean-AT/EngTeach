package com.apps.englishteach.learner.domain;

import java.time.Instant;
import java.util.Objects;

public record Learner(
        LearnerId id,
        String displayName,
        LearnerLevel level,
        LearnerStatus status,
        Instant registeredAt,
        Instant updatedAt) {

    public Learner {
        Objects.requireNonNull(id, "id must not be null");
        displayName = requireText(displayName, "displayName", 120);
        Objects.requireNonNull(level, "level must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(registeredAt, "registeredAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        if (updatedAt.isBefore(registeredAt)) {
            throw new IllegalArgumentException("updatedAt must not be before registeredAt");
        }
    }

    public static Learner register(LearnerId id, String displayName, LearnerLevel level, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Learner(id, displayName, level, LearnerStatus.ACTIVE, now, now);
    }

    public Learner rename(String newDisplayName, Instant now) {
        ensureNotDeactivated();
        return new Learner(id, newDisplayName, level, status, registeredAt, requireLater(now));
    }

    public Learner changeLevel(LearnerLevel newLevel, Instant now) {
        ensureNotDeactivated();
        Objects.requireNonNull(newLevel, "newLevel must not be null");
        return new Learner(id, displayName, newLevel, status, registeredAt, requireLater(now));
    }

    public Learner suspend(Instant now) {
        if (status != LearnerStatus.ACTIVE) {
            throw new IllegalStateException("Only active learners can be suspended");
        }
        return transitionTo(LearnerStatus.SUSPENDED, now);
    }

    public Learner reactivate(Instant now) {
        if (status != LearnerStatus.SUSPENDED) {
            throw new IllegalStateException("Only suspended learners can be reactivated");
        }
        return transitionTo(LearnerStatus.ACTIVE, now);
    }

    public Learner deactivate(Instant now) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Learner is already deactivated");
        }
        return transitionTo(LearnerStatus.DEACTIVATED, now);
    }

    public boolean isActive() {
        return status == LearnerStatus.ACTIVE;
    }

    private Learner transitionTo(LearnerStatus target, Instant now) {
        return new Learner(id, displayName, level, target, registeredAt, requireLater(now));
    }

    private void ensureNotDeactivated() {
        if (status.isTerminal()) {
            throw new IllegalStateException("Deactivated learners cannot be modified");
        }
    }

    private Instant requireLater(Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        if (now.isBefore(updatedAt)) {
            throw new IllegalArgumentException("now must not be before the last update");
        }
        return now;
    }

    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        String normalized = value.strip();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return normalized;
    }
}
