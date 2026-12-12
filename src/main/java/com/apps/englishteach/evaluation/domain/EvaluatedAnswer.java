package com.apps.englishteach.evaluation.domain;

import com.apps.englishteach.question.domain.QuestionId;

import java.util.Objects;

public record EvaluatedAnswer(QuestionId questionId, AnswerOutcome outcome) {

    public EvaluatedAnswer {
        Objects.requireNonNull(questionId, "questionId must not be null");
        Objects.requireNonNull(outcome, "outcome must not be null");
    }
}
