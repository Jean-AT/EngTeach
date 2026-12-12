package com.apps.englishteach.question.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuestionTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void singleChoiceQuestionCanBePublishedAndArchived() {
        Question question = Question.draft(
                QuestionId.newId(),
                "Choose the greeting",
                QuestionType.SINGLE_CHOICE,
                QuestionDifficulty.EASY,
                List.of(new AnswerOption("Hello", true), new AnswerOption("Goodbye", false)),
                T0);

        Question published = question.publish(T0.plusSeconds(1));
        Question archived = published.archive(T0.plusSeconds(2));

        assertEquals(QuestionStatus.PUBLISHED, published.status());
        assertEquals(QuestionStatus.ARCHIVED, archived.status());
    }

    @Test
    void singleChoiceQuestionRequiresExactlyOneCorrectOption() {
        assertThrows(IllegalArgumentException.class, () -> Question.draft(
                QuestionId.newId(),
                "Choose the greeting",
                QuestionType.SINGLE_CHOICE,
                QuestionDifficulty.EASY,
                List.of(new AnswerOption("Hello", true), new AnswerOption("Hi", true)),
                T0));
    }

    @Test
    void shortTextQuestionCannotDefineOptions() {
        assertThrows(IllegalArgumentException.class, () -> Question.draft(
                QuestionId.newId(),
                "Translate hello",
                QuestionType.SHORT_TEXT,
                QuestionDifficulty.EASY,
                List.of(new AnswerOption("Hola", true)),
                T0));
    }

    @Test
    void archivedQuestionCannotBePublished() {
        Question archived = Question.draft(
                QuestionId.newId(),
                "Choose the greeting",
                QuestionType.SINGLE_CHOICE,
                QuestionDifficulty.EASY,
                List.of(new AnswerOption("Hello", true), new AnswerOption("Goodbye", false)),
                T0).archive(T0.plusSeconds(1));

        assertThrows(IllegalStateException.class, () -> archived.publish(T0.plusSeconds(2)));
    }
}
