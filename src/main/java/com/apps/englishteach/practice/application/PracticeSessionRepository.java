package com.apps.englishteach.practice.application;

import com.apps.englishteach.practice.domain.PracticeSession;
import com.apps.englishteach.practice.domain.PracticeSessionId;

import java.util.Optional;

public interface PracticeSessionRepository {

    Optional<PracticeSession> findById(PracticeSessionId id);

    PracticeSession save(PracticeSession session);
}
