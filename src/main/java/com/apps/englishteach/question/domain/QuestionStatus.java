package com.apps.englishteach.question.domain;

public enum QuestionStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    public boolean isTerminal() {
        return this == ARCHIVED;
    }
}
