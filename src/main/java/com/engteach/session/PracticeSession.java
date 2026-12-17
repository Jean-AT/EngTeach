package com.engteach.session;

import com.engteach.profile.PracticeMode;
import java.time.OffsetDateTime;

public record PracticeSession(
        String sessionId,
        String learnerId,
        String questionId,
        PracticeMode practiceMode,
        SessionStatus status,
        int attemptCount,
        OffsetDateTime startedAt,
        OffsetDateTime completedAt,
        OffsetDateTime abandonedAt) {}
