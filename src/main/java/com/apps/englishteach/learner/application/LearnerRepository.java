package com.apps.englishteach.learner.application;

import com.apps.englishteach.learner.domain.Learner;
import com.apps.englishteach.learner.domain.LearnerId;

import java.util.Optional;

public interface LearnerRepository {

    Optional<Learner> findById(LearnerId id);

    Learner save(Learner learner);
}
