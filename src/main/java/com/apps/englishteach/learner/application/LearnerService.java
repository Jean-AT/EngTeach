package com.apps.englishteach.learner.application;

import com.apps.englishteach.learner.domain.Learner;
import com.apps.englishteach.learner.domain.LearnerId;
import com.apps.englishteach.learner.domain.LearnerLevel;

import java.time.Clock;
import java.util.Objects;

public final class LearnerService {

    private final LearnerRepository repository;
    private final Clock clock;

    public LearnerService(LearnerRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Learner register(String displayName, LearnerLevel level) {
        Learner learner = Learner.register(LearnerId.newId(), displayName, level, clock.instant());
        return repository.save(learner);
    }

    public Learner rename(LearnerId id, String displayName) {
        return save(load(id).rename(displayName, clock.instant()));
    }

    public Learner changeLevel(LearnerId id, LearnerLevel level) {
        return save(load(id).changeLevel(level, clock.instant()));
    }

    public Learner suspend(LearnerId id) {
        return save(load(id).suspend(clock.instant()));
    }

    public Learner reactivate(LearnerId id) {
        return save(load(id).reactivate(clock.instant()));
    }

    public Learner deactivate(LearnerId id) {
        return save(load(id).deactivate(clock.instant()));
    }

    public Learner find(LearnerId id) {
        return load(id);
    }

    private Learner load(LearnerId id) {
        Objects.requireNonNull(id, "id must not be null");
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Learner not found: " + id.value()));
    }

    private Learner save(Learner learner) {
        return repository.save(learner);
    }
}
