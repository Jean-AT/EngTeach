package com.engteach.session;

import java.util.Optional;

public interface PracticeSessionRepository {

    PracticeSession create(String learnerId, String questionId, com.engteach.profile.PracticeMode practiceMode);

    PracticeSession createRetry(String learnerId, PracticeSession original);

    Optional<PracticeSession> findByIdAndLearner(String sessionId, String learnerId);

    PracticeSession transition(String sessionId, String learnerId, SessionStatus expected, SessionStatus target);
}
