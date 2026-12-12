package com.apps.englishteach.practice.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.question.domain.QuestionId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PracticeSessionTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void sessionMovesFromCreatedToCompleted() {
        PracticeSession session = PracticeSession.create(
                PracticeSessionId.newId(), LearnerId.newId(), List.of(QuestionId.newId()), T0);

        assertEquals(PracticeStatus.CREATED, session.status());

        PracticeSession started = session.start(T0.plusSeconds(1));
        assertEquals(PracticeStatus.IN_PROGRESS, started.status());

        PracticeSession completed = started.complete(T0.plusSeconds(2));
        assertEquals(PracticeStatus.COMPLETED, completed.status());
        assertTrue(completed.isFinished());
    }

    @Test
    void cannotCompleteBeforeStarting() {
        PracticeSession session = PracticeSession.create(
                PracticeSessionId.newId(), LearnerId.newId(), List.of(QuestionId.newId()), T0);

        assertThrows(IllegalStateException.class, () -> session.complete(T0.plusSeconds(1)));
    }

    @Test
    void createdSessionCanBeAbandoned() {
        PracticeSession session = PracticeSession.create(
                PracticeSessionId.newId(), LearnerId.newId(), List.of(QuestionId.newId()), T0);

        PracticeSession abandoned = session.abandon(T0.plusSeconds(1));

        assertEquals(PracticeStatus.ABANDONED, abandoned.status());
        assertTrue(abandoned.isFinished());
    }

    @Test
    void duplicateQuestionIdsAreRejected() {
        QuestionId questionId = QuestionId.newId();

        assertThrows(IllegalArgumentException.class, () -> PracticeSession.create(
                PracticeSessionId.newId(), LearnerId.newId(), List.of(questionId, questionId), T0));
    }
}
