package com.apps.englishteach.question.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuestionTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void openInterviewQuestionCanBePublishedAndArchived() {
        Question question = Question.draft(
                QuestionId.newId(),
                "Describe a production incident you resolved",
                InterviewCategory.BEHAVIORAL,
                QuestionDifficulty.MEDIUM,
                List.of("Problem solving", "Ownership"),
                T0);

        Question published = question.publish(T0.plusSeconds(1));
        Question archived = published.archive(T0.plusSeconds(2));

        assertEquals("Describe a production incident you resolved", question.prompt());
        assertEquals(InterviewCategory.BEHAVIORAL, question.category());
        assertEquals(List.of("Problem solving", "Ownership"), question.expectedCompetencies());
        assertEquals(QuestionStatus.PUBLISHED, published.status());
        assertEquals(QuestionStatus.ARCHIVED, archived.status());
    }

    @Test
    void expectedCompetenciesAreRequired() {
        assertThrows(IllegalArgumentException.class, () -> Question.draft(
                QuestionId.newId(),
                "Explain dependency injection",
                InterviewCategory.TECHNICAL,
                QuestionDifficulty.EASY,
                List.of(),
                T0));
    }

    @Test
    void expectedCompetenciesMustBeUnique() {
        assertThrows(IllegalArgumentException.class, () -> Question.draft(
                QuestionId.newId(),
                "Explain dependency injection",
                InterviewCategory.TECHNICAL,
                QuestionDifficulty.EASY,
                List.of("Design", "design"),
                T0));
    }

    @Test
    void archivedQuestionCannotBePublished() {
        Question archived = Question.draft(
                QuestionId.newId(),
                "Explain dependency injection",
                InterviewCategory.TECHNICAL,
                QuestionDifficulty.EASY,
                List.of("Design"),
                T0).archive(T0.plusSeconds(1));

        assertThrows(IllegalStateException.class, () -> archived.publish(T0.plusSeconds(2)));
    }
}
