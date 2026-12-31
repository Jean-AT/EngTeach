package com.engteach.session;

import com.engteach.api.DomainConflictException;
import com.engteach.api.ResourceNotFoundException;
import com.engteach.profile.PracticeMode;
import com.engteach.question.QuestionRepository;
import org.springframework.stereotype.Service;

@Service
public final class PracticeSessionService {

    private final PracticeSessionRepository repository;
    private final QuestionRepository questionRepository;

    public PracticeSessionService(PracticeSessionRepository repository, QuestionRepository questionRepository) {
        this.repository = repository;
        this.questionRepository = questionRepository;
    }

    public PracticeSession create(String learnerId, String questionId, PracticeMode practiceMode) {
        questionRepository
                .findActiveById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question was not found"));
        return repository.create(learnerId, questionId, practiceMode);
    }

    public PracticeSession get(String learnerId, String sessionId) {
        return repository
                .findByIdAndLearner(sessionId, learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Practice session was not found"));
    }

    public PracticeSession complete(String learnerId, String sessionId) {
        ensureInProgress(learnerId, sessionId);
        try {
            return repository.transition(sessionId, learnerId, SessionStatus.IN_PROGRESS, SessionStatus.COMPLETED);
        } catch (IllegalStateException exception) {
            throw new DomainConflictException("Practice session cannot be completed");
        }
    }

    public PracticeSession abandon(String learnerId, String sessionId) {
        ensureInProgress(learnerId, sessionId);
        try {
            return repository.transition(sessionId, learnerId, SessionStatus.IN_PROGRESS, SessionStatus.ABANDONED);
        } catch (IllegalStateException exception) {
            throw new DomainConflictException("Practice session cannot be abandoned");
        }
    }

    public PracticeSession retry(String learnerId, String sessionId) {
        PracticeSession original = get(learnerId, sessionId);
        if (original.status() == SessionStatus.IN_PROGRESS) {
            throw new DomainConflictException("Practice session must be completed before retrying");
        }
        return repository.createRetry(learnerId, original);
    }

    private void ensureInProgress(String learnerId, String sessionId) {
        PracticeSession session = get(learnerId, sessionId);
        if (session.status() != SessionStatus.IN_PROGRESS) {
            throw new DomainConflictException("Practice session is already closed");
        }
    }
}
