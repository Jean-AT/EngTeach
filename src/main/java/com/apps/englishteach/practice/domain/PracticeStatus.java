package com.apps.englishteach.practice.domain;

public enum PracticeStatus {
    CREATED,
    IN_PROGRESS,
    COMPLETED,
    ABANDONED;

    public boolean isTerminal() {
        return this == COMPLETED || this == ABANDONED;
    }
}
