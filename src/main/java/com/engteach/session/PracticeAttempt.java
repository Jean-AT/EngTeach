package com.engteach.session;

import java.time.OffsetDateTime;

public record PracticeAttempt(
        String attemptId,
        String sessionId,
        String learnerId,
        String answerText,
        String evaluationStatus,
        OffsetDateTime submittedAt,
        String rubricVersion,
        String evaluationResultJson,
        String questionPrompt,
        String questionCategory,
        String practiceMode,
        String questionId,
        int attemptNumber,
        String parentSessionId,
        Integer durationMillis) {}
