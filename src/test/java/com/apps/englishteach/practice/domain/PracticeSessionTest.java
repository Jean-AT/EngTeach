package com.apps.englishteach.practice.domain;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.question.domain.QuestionId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PracticeSessionTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void sessionMovesFromCreatedToCompleted() {
        PracticeSession session = PracticeSession.create(
                PracticeSessionId.newId(), LearnerId.newId(), List.of(QuestionId.newId()), T0);

        assertEquals(PracticeStatus.CREATED, session.status());
        assertNull(session.startedAt());
        assertNull(session.finishedAt());

        PracticeSession started = session.start(T0.plusSeconds(1));
        assertEquals(PracticeStatus.IN_PROGRESS, started.status());
        assertEquals(T0.plusSeconds(1), started.startedAt());
        assertNull(started.finishedAt());

        PracticeSession completed = started.complete(T0.plusSeconds(2));
        assertEquals(PracticeStatus.COMPLETED, completed.status());
        assertEquals(T0.plusSeconds(2), completed.finishedAt());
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
        assertNull(abandoned.startedAt());
        assertEquals(T0.plusSeconds(1), abandoned.finishedAt());
        assertTrue(abandoned.isFinished());
    }

    @Test
    void startedSessionAbandonedKeepsOrderedTimeline() {
        PracticeSession started = PracticeSession.create(
                        PracticeSessionId.newId(), LearnerId.newId(), List.of(QuestionId.newId()), T0)
                .start(T0.plusSeconds(1));

        PracticeSession abandoned = started.abandon(T0.plusSeconds(2));

        assertEquals(timeline(T0, T0.plusSeconds(1), T0.plusSeconds(2)),
                timeline(abandoned.createdAt(), abandoned.startedAt(), abandoned.finishedAt()));
    }

    @Test
    void createdSessionRejectsTimelineFields() {
        assertThrows(IllegalArgumentException.class, () -> new PracticeSession(
                PracticeSessionId.newId(),
                LearnerId.newId(),
                List.of(QuestionId.newId()),
                PracticeStatus.CREATED,
                T0,
                T0.plusSeconds(1),
                null));
        assertThrows(IllegalArgumentException.class, () -> new PracticeSession(
                PracticeSessionId.newId(),
                LearnerId.newId(),
                List.of(QuestionId.newId()),
                PracticeStatus.CREATED,
                T0,
                null,
                T0.plusSeconds(1)));
    }

    @Test
    void abandonedSessionRejectsStartedAtBeforeCreation() {
        assertThrows(IllegalArgumentException.class, () -> new PracticeSession(
                PracticeSessionId.newId(),
                LearnerId.newId(),
                List.of(QuestionId.newId()),
                PracticeStatus.ABANDONED,
                T0,
                T0.minusSeconds(1),
                T0.plusSeconds(1)));
    }

    @Test
    void abandonedSessionRejectsFinishedBeforeStarted() {
        assertThrows(IllegalArgumentException.class, () -> new PracticeSession(
                PracticeSessionId.newId(),
                LearnerId.newId(),
                List.of(QuestionId.newId()),
                PracticeStatus.ABANDONED,
                T0,
                T0.plusSeconds(2),
                T0.plusSeconds(1)));
    }

    @Test
    void duplicateQuestionIdsAreRejected() {
        QuestionId questionId = QuestionId.newId();

        assertThrows(IllegalArgumentException.class, () -> PracticeSession.create(
                PracticeSessionId.newId(), LearnerId.newId(), List.of(questionId, questionId), T0));
    }

    private static List<Instant> timeline(Instant createdAt, Instant startedAt, Instant finishedAt) {
        return List.of(createdAt, startedAt, finishedAt);
    }
}
