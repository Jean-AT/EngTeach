package com.apps.englishteach.learner.domain;

public enum LearnerStatus {
    ACTIVE,
    SUSPENDED,
    DEACTIVATED;

    public boolean isTerminal() {
        return this == DEACTIVATED;
    }
}
