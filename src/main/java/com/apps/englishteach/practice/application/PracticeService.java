package com.apps.englishteach.practice.application;

import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.practice.domain.PracticeSession;
import com.apps.englishteach.practice.domain.PracticeSessionId;
import com.apps.englishteach.question.domain.QuestionId;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class PracticeService {

    private final PracticeSessionRepository repository;
    private final Clock clock;

    public PracticeService(PracticeSessionRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public PracticeSession createSession(LearnerId learnerId, List<QuestionId> questionIds) {
        PracticeSession session = PracticeSession.create(
                PracticeSessionId.newId(), learnerId, questionIds, clock.instant());
        return repository.save(session);
    }

    public PracticeSession start(PracticeSessionId id) {
        return save(load(id).start(clock.instant()));
    }

    public PracticeSession complete(PracticeSessionId id) {
        return save(load(id).complete(clock.instant()));
    }

    public PracticeSession abandon(PracticeSessionId id) {
        return save(load(id).abandon(clock.instant()));
    }

    public PracticeSession find(PracticeSessionId id) {
        return load(id);
    }

    private PracticeSession load(PracticeSessionId id) {
        Objects.requireNonNull(id, "id must not be null");
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Practice session not found: " + id.value()));
    }

    private PracticeSession save(PracticeSession session) {
        return repository.save(session);
    }
}
