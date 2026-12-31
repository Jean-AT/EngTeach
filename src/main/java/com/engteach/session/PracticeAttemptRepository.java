package com.engteach.session;

import java.util.List;
import java.util.Optional;

public interface PracticeAttemptRepository {

    PracticeAttempt submit(String learnerId, PracticeSession session, AnswerRequest answer);

    PracticeAttempt saveFeedback(PracticeAttempt attempt, String json);

    Optional<PracticeAttempt> findBySessionAndLearner(String sessionId, String learnerId);

    List<PracticeAttempt> findHistory(String sessionId, String learnerId);

    List<PracticeAttempt> findHistory(String learnerId);
}
