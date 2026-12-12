package com.apps.englishteach.learner.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearnerTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void registrationCreatesAnActiveLearner() {
        Learner learner = Learner.register(LearnerId.newId(), "  Ana  ", LearnerLevel.BEGINNER, T0);

        assertEquals("Ana", learner.displayName());
        assertEquals(LearnerStatus.ACTIVE, learner.status());
        assertTrue(learner.isActive());
    }

    @Test
    void learnerCanBeSuspendedReactivatedAndDeactivated() {
        Learner learner = Learner.register(LearnerId.newId(), "Ana", LearnerLevel.BEGINNER, T0);

        Learner suspended = learner.suspend(T0.plusSeconds(1));
        assertEquals(LearnerStatus.SUSPENDED, suspended.status());

        Learner reactivated = suspended.reactivate(T0.plusSeconds(2));
        assertEquals(LearnerStatus.ACTIVE, reactivated.status());

        Learner deactivated = reactivated.deactivate(T0.plusSeconds(3));
        assertEquals(LearnerStatus.DEACTIVATED, deactivated.status());
    }

    @Test
    void deactivatedLearnerCannotChangeAgain() {
        Learner learner = Learner.register(LearnerId.newId(), "Ana", LearnerLevel.BEGINNER, T0)
                .deactivate(T0.plusSeconds(1));

        assertThrows(IllegalStateException.class, () -> learner.suspend(T0.plusSeconds(2)));
        assertThrows(IllegalStateException.class, () -> learner.rename("Other", T0.plusSeconds(2)));
    }

    @Test
    void blankDisplayNameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Learner.register(LearnerId.newId(), "  ", LearnerLevel.BEGINNER, T0));
    }
}
