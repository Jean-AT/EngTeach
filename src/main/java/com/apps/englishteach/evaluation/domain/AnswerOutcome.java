package com.apps.englishteach.evaluation.domain;

public enum AnswerOutcome {
    CORRECT(2),
    PARTIALLY_CORRECT(1),
    INCORRECT(0);

    private final int points;

    AnswerOutcome(int points) {
        this.points = points;
    }

    public int points() {
        return points;
    }
}
