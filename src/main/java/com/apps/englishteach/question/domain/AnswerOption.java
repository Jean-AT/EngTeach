package com.apps.englishteach.question.domain;

public record AnswerOption(String text, boolean correct) {

    public AnswerOption {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("text must not be blank");
        }
        text = text.strip();
    }
}
