package com.engteach.session;

import java.util.Optional;

public interface PracticeAttemptRepository {

    PracticeAttempt submit(String learnerId, PracticeSession session, String answerText);

    Optional<PracticeAttempt> findBySessionAndLearner(String sessionId, String learnerId);
}
